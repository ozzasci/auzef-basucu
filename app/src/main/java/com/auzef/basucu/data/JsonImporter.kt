package com.auzef.basucu.data

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName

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

object JsonImporter {
    private val gson = Gson()

    /**
     * JSON metnini okur ve tüm soruları eksiksiz olarak veritabanına kaydeder.
     */
    suspend fun importFromJson(dao: AuzefDao, jsonText: String, varsayilanKategori: String? = null): Result<Int> {
        return try {
            val paket = gson.fromJson(jsonText, JsonPaket::class.java)
            if (paket == null || paket.sorular.isEmpty()) {
                return Result.failure(IllegalArgumentException("JSON içinde soru bulunamadı."))
            }

            val kategori = (varsayilanKategori ?: paket.kategori ?: "deneme")
                .trim()
                .lowercase()
                .let {
                    when {
                        it.contains("vize") -> "vize"
                        it.contains("final") -> "final"
                        else -> "deneme"
                    }
                }

            val paketId = dao.insertPaket(
                PaketEntity(
                    ders = paket.ders?.trim().takeUnless { it.isNullOrEmpty() } ?: "Genel Ders",
                    kategori = kategori,
                    donem = paket.donem?.trim().takeUnless { it.isNullOrEmpty() } ?: "Genel",
                    soruSayisi = paket.sorular.size
                )
            )

            val entityList = paket.sorular.map { s ->
                SoruEntity(
                    paketId = paketId,
                    ders = paket.ders?.trim().takeUnless { it.isNullOrEmpty() } ?: "Genel Ders",
                    kategori = kategori,
                    donem = paket.donem?.trim().takeUnless { it.isNullOrEmpty() } ?: "Genel",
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
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
