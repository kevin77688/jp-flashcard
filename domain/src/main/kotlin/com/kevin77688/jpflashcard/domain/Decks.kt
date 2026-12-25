package com.kevin77688.jpflashcard.domain

import kotlin.random.Random

/**
 * Deck names, as passed in the review route, and the cards each one holds:
 * `words` (due words), `words-all`, `confusable` (易混字) and `kana:<script prefix>:<group or ALL>`.
 */
object Decks {
    const val DUE_WORDS = "words"
    const val ALL_WORDS = "words-all"
    const val CONFUSABLE = "confusable"
    private const val ALL_GROUPS = "ALL"

    fun kana(script: KanaScript, group: KanaGroup? = null) = "kana:${script.prefix}:${group?.name ?: ALL_GROUPS}"

    fun build(deck: String, words: List<WordCard>, progress: Map<String, SrsState>, now: Long, random: Random = Random): List<ReviewItem> {
        fun card(sound: KanaSound, script: KanaScript) =
            ReviewItem.KanaCard(sound, script, progress[sound.cardId(script)] ?: SrsState())

        return when {
            deck == DUE_WORDS -> words.filter { it.srs.due <= now }.sortedBy { it.srs.due }.map { ReviewItem.Word(it) }
            deck == ALL_WORDS -> words.shuffled(random).map { ReviewItem.Word(it) }
            deck == CONFUSABLE -> Kana.confusables.flatMap { listOf(it.first, it.second) }.distinct().mapNotNull { glyph ->
                val script = if (glyph.all { it in '゠'..'ヿ' }) KanaScript.KATAKANA else KanaScript.HIRAGANA
                Kana.all.firstOrNull { it.text(script) == glyph }?.let { card(it, script) }
            }.shuffled(random).take(20)
            deck.startsWith("kana:") -> {
                val (_, prefix, groupName) = deck.split(":")
                val script = KanaScript.entries.first { it.prefix == prefix }
                val sounds = if (groupName == ALL_GROUPS) Kana.all else Kana.sounds(KanaGroup.valueOf(groupName))
                val items = sounds.map { card(it, script) }
                val due = items.filter { !it.srs.isNew && it.srs.due <= now }.sortedBy { it.srs.due }
                val fresh = items.filter { it.srs.isNew }
                val rest = items.filter { !it.srs.isNew && it.srs.due > now }.shuffled(random)
                val limit = if (groupName == ALL_GROUPS) 20 else 25
                (due + fresh).take(limit).ifEmpty { rest.take(limit) }
            }
            else -> emptyList()
        }
    }
}
