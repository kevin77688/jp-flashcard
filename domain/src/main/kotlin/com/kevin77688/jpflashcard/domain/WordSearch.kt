package com.kevin77688.jpflashcard.domain

/** Words matching [query], typed as romaji, kana, kanji, Chinese or English. A blank query matches all. */
fun List<WordCard>.search(query: String): List<WordCard> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return this
    val asKana = Romaji.toKana(q)
    return filter { w ->
        w.kana.contains(asKana) || Romaji.toHiragana(w.kana).contains(asKana) ||
            w.kanji.orEmpty().contains(q) || w.meaning.contains(q) || w.romaji.contains(q) ||
            w.meaningEn.lowercase().contains(q)
    }
}
