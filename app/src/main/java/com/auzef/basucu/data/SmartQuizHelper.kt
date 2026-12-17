package com.auzef.basucu.data

import android.content.Context

data class ShuffledOptions(
    val options: List<Pair<String, String>>, // (Yeni Harf "A".."E", Şık Metni)
    val correctLetter: String                // Karıştırılmış doğru şık harfi
)

object SmartQuizHelper {
    private const val PREFS = "auzef_smart_quiz"
    private const val KEY_SEEN_IDS = "seen_question_ids"

    fun getSeenIds(context: Context): Set<Long> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_SEEN_IDS, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun markSeen(context: Context, soruId: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_SEEN_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(soruId.toString())
        prefs.edit().putStringSet(KEY_SEEN_IDS, current).apply()
    }

    fun clearSeen(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SEEN_IDS)
            .apply()
    }

    /**
     * Akıllı Soru Seçimi:
     * 1) Hiç çözülmemiş sorular (kendi içinde rastgele)
     * 2) En çok yanlış yapılan sorular (yanlisSayisi yüksek olanlar üstte, aynı sayıda olanlar rastgele)
     * 3) Geri kalan çözülmüş sorular (rastgele)
     */
    fun selectSmart(context: Context, source: List<SoruEntity>, limit: Int): List<SoruEntity> {
        if (source.isEmpty()) return emptyList()
        val seenIds = getSeenIds(context)

        val unseen = source.filter { it.id !in seenIds }.shuffled()
        val seenWrong = source
            .filter { it.id in seenIds && it.yanlisSayisi > 0 }
            .shuffled()
            .sortedByDescending { it.yanlisSayisi }
        val seenClean = source.filter { it.id in seenIds && it.yanlisSayisi == 0 }.shuffled()

        val ordered = unseen + seenWrong + seenClean
        return if (limit > 0) ordered.take(limit) else ordered
    }

    /**
     * Şıkların metinlerini rastgele karıştırır ve doğru cevabın yeni harfini döndürür.
     */
    fun shuffleOptions(soru: SoruEntity): ShuffledOptions {
        val originals = buildList {
            if (soru.secenekA.isNotBlank()) add("A" to soru.secenekA)
            if (soru.secenekB.isNotBlank()) add("B" to soru.secenekB)
            if (soru.secenekC.isNotBlank()) add("C" to soru.secenekC)
            if (soru.secenekD.isNotBlank()) add("D" to soru.secenekD)
            if (soru.secenekE.isNotBlank()) add("E" to soru.secenekE)
        }
        val origCorrect = soru.dogruCevap.trim().uppercase()
        val letters = listOf("A", "B", "C", "D", "E")
        val shuffled = originals.shuffled()

        var newCorrect = origCorrect
        val mapped = shuffled.mapIndexed { idx, (oldLetter, text) ->
            val newLetter = letters.getOrElse(idx) { oldLetter }
            if (oldLetter == origCorrect) newCorrect = newLetter
            newLetter to text
        }
        return ShuffledOptions(options = mapped, correctLetter = newCorrect)
    }
}