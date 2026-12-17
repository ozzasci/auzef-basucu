package com.auzef.basucu.data

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken

// 1. Format: Tek paket ({ "ders": "...", "sorular": [...] })
data class JsonPaket(
    @SerializedName("ders") val ders: String? = "Genel Ders",
    @SerializedName("kategori") val kategori: String? = "deneme",
    @SerializedName("donem") val donem: String? = "Genel",
    @SerializedName("sorular") val sorular: List<JsonSoru> = emptyList()
)

data class JsonSoru(
    @SerializedName("soru") val soru: String? = "",
    @SerializedName("secenekler") val secenekler: Map<String, String>? = emptyMap(),
    @SerializedName("dogruCevap") val dogruCevap: String? = "A",
    @SerializedName("aciklama") val aciklama: String? = ""
)

// 2. & 3. Format: Düz dizi (courseId+answer VEYA subject+correctIndex)
data class FlatJsonSoru(
    @SerializedName("id") val id: String? = null,
    @SerializedName("courseId") val courseId: String? = null,
    @SerializedName("subject") val subject: String? = null,
    @SerializedName("unit") val unit: Int? = null,
    @SerializedName("question") val question: String? = null,
    @SerializedName("options") val options: List<String>? = null,
    @SerializedName("answer") val answer: String? = null,
    @SerializedName("correctIndex") val correctIndex: Int? = null,
    @SerializedName("explanation") val explanation: String? = null
)

object JsonImporter {
    private val gson = Gson()

    private fun normalizeKategori(raw: String?): String {
        return (raw ?: "deneme").trim().lowercase().let {
            when {
                it.contains("vize") -> "vize"
                it.contains("final") -> "final"
                else -> "deneme"
            }
        }
    }

    private fun formatDersAdi(courseId: String?, subject: String?): String {
        if (!subject.isNullOrBlank()) return subject.trim()
        return when (courseId?.trim()?.lowercase()) {
            "gayrimuslimler_20yy" -> "20. Yüzyılda Gayrimüslimler"
            "osmanli_1789_1908" -> "Osmanlı Tarihi (1789-1908)"
            "osmanli_iktisat" -> "Osmanlı ktisat Tarihi"
            "osmanli_teskilat_kultur" -> "Osmanlı Teşkilat ve Kültür"
            "somurgecilik_tarihi" -> "Sömürgecilik Tarihi"
            "osmanli_diplomasi" -> "Osmanlı Diplomasi Tarihi"
            else -> courseId?.replace("_", " ")?.replaceFirstChar { it.uppercase() } ?: "Genel Ders"
        }
    }

    suspend fun importFromJson(dao: AuzefDao, jsonText: String, varsayilanKategori: String? = null): Result<Int> {
        return try {
            val trimmed = jsonText.trim()
            val root = JsonParser.parseString(trimmed)
            val kategori = normalizeKategori(varsayilanKategori)

            if (root.isJsonArray) {
                val type = object : TypeToken<List<FlatJsonSoru>>() {}.type
                val list: List<FlatJsonSoru> = gson.fromJson(trimmed, type) ?: emptyList()
                if (list.isEmpty()) {
                    return Result.failure(IllegalArgumentException("JSON dizisi boş."))
                }

                val gruplar = list.groupBy { formatDersAdi(it.courseId, it.subject) }
                var toplamYuklenen = 0
                val harfler = listOf("A", "B", "C", "D", "E")

                for ((dersAdi, sorular) in gruplar) {
                    val paketId = dao.insertPaket(
                        PaketEntity(
                            ders = dersAdi,
                            kategori = kategori,
                            donem = "Birleşik Paket",
                            soruSayisi = sorular.size
                        )
                    )

                    val entityList = sorular.map { s ->
                        val opts = s.options ?: emptyList()
                        val dogruHarf = when {
                            s.correctIndex != null && s.correctIndex in harfler.indices -> harfler[s.correctIndex]
                            !s.answer.isNullOrBlank() -> {
                                val dogruMetin = s.answer.trim()
                                val idx = opts.indexOfFirst { it.trim() == dogruMetin }
                                when {
                                    idx in harfler.indices -> harfler[idx]
                                    dogruMetin.length == 1 && dogruMetin.uppercase() in harfler -> dogruMetin.uppercase()
                                    else -> "A"
                                }
                            }
                            else -> "A"
                        }

                        SoruEntity(
                            paketId = paketId,
                            ders = dersAdi,
                            kategori = kategori,
                            donem = s.unit?.let { "Ünite $it" } ?: "Deneme",
                            soruMetni = s.question?.trim() ?: "",
                            secenekA = opts.getOrNull(0)?.trim() ?: "",
                            secenekB = opts.getOrNull(1)?.trim() ?: "",
                            secenekC = opts.getOrNull(2)?.trim() ?: "",
                            secenekD = opts.getOrNull(3)?.trim() ?: "",
                            secenekE = opts.getOrNull(4)?.trim() ?: "",
                            dogruCevap = dogruHarf,
                            aciklama = s.explanation?.trim() ?: ""
                        )
                    }

                    dao.insertSorular(entityList)
                    toplamYuklenen += entityList.size
                }

                Result.success(toplamYuklenen)
            } else {
                val paket = gson.fromJson(trimmed, JsonPaket::class.java)
                if (paket == null || paket.sorular.isEmpty()) {
                    return Result.failure(IllegalArgumentException("JSON içinde soru bulunamadı."))
                }

                val seciliKategori = normalizeKategori(varsayilanKategori ?: paket.kategori)
                val dersAdi = paket.ders?.trim().takeUnless { it.isNullOrEmpty() } ?: "Genel Ders"
                val donemAdi = paket.donem?.trim().takeUnless { it.isNullOrEmpty() } ?: "Genel"

                val paketId = dao.insertPaket(
                    PaketEntity(
                        ders = dersAdi,
                        kategori = seciliKategori,
                        donem = donemAdi,
                        soruSayisi = paket.sorular.size
                    )
                )

                val entityList = paket.sorular.map { s ->
                    SoruEntity(
                        paketId = paketId,
                        ders = dersAdi,
                        kategori = seciliKategori,
                        donem = donemAdi,
                        soruMetni = s.soru?.trim() ?: "",
                        secenekA = s.secenekler?.get("A") ?: "",
                        secenekB = s.secenekler?.get("B") ?: "",
                        secenekC = s.secenekler?.get("C") ?: "",
                        secenekD = s.secenekler?.get("D") ?: "",
                        secenekE = s.secenekler?.get("E") ?: "",
                        dogruCevap = s.dogruCevap?.trim()?.uppercase() ?: "A",
                        aciklama = s.aciklama?.trim() ?: ""
                    )
                }

                dao.insertSorular(entityList)
                Result.success(entityList.size)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}