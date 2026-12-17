package com.auzef.basucu.data

object ManualQuestionHelper {
    suspend fun addManualQuestion(
        dao: AuzefDao,
        kategori: String,
        ders: String,
        donem: String,
        soruMetni: String,
        secenekA: String,
        secenekB: String,
        secenekC: String,
        secenekD: String,
        secenekE: String,
        dogruCevap: String,
        aciklama: String
    ): Result<Unit> {
        return try {
            val cleanDers = ders.trim().ifBlank { "Genel Kültür" }
            val cleanDonem = donem.trim().ifBlank { "Manuel" }
            val cleanKat = kategori.trim().lowercase().ifBlank { "vize" }

            // Aynı ders + kategori için yeni bir paket kaydı açmak yerine tek satır olarak ekle
            val paketId = dao.insertPaket(
                PaketEntity(
                    ders = "$cleanDers (Manuel)",
                    kategori = cleanKat,
                    donem = cleanDonem,
                    soruSayisi = 1
                )
            )

            dao.insertSoru(
                SoruEntity(
                    paketId = paketId,
                    ders = cleanDers,
                    kategori = cleanKat,
                    donem = cleanDonem,
                    soruMetni = soruMetni.trim(),
                    secenekA = secenekA.trim(),
                    secenekB = secenekB.trim(),
                    secenekC = secenekC.trim(),
                    secenekD = secenekD.trim(),
                    secenekE = secenekE.trim(),
                    dogruCevap = dogruCevap.trim().uppercase(),
                    aciklama = aciklama.trim()
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}