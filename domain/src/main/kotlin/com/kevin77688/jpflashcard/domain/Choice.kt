package com.kevin77688.jpflashcard.domain

import kotlin.random.Random

/** A multiple-choice question. [japanese] says whether the options are kana (styled as Japanese). */
data class Choice(val options: List<String>, val answer: Int, val japanese: Boolean) {
    companion object {
        /** Null when there is no answer to show or nothing to tell it apart from. */
        fun build(item: ReviewItem, words: List<WordCard>, confusableDeck: Boolean, random: Random = Random): Choice? {
            val (right, pool, japanese) = when (item) {
                is ReviewItem.Word -> Triple(
                    item.card.shownMeaning,
                    words.filter { it.id != item.card.id }.map { it.shownMeaning },
                    false,
                )
                is ReviewItem.KanaCard -> {
                    val glyph = item.sound.text(item.script)
                    val twins = Kana.confusables.filter { it.first == glyph || it.second == glyph }
                        .map { if (it.first == glyph) it.second else it.first }
                    val sameGroup = Kana.sounds(item.sound.group).filter { it != item.sound }.shuffled(random)
                    if (confusableDeck) {
                        // Hear it, then pick the right glyph out of its look-alikes.
                        Triple(glyph, twins + sameGroup.map { it.text(item.script) }, true)
                    } else {
                        val twinRomaji = twins.mapNotNull { t -> Kana.all.firstOrNull { it.hiragana == Romaji.toHiragana(t) }?.romaji }
                        Triple(item.sound.romaji, twinRomaji + sameGroup.map { it.romaji }, false)
                    }
                }
            }
            if (right.isBlank()) return null
            // Look-alikes come first in the pool, so they always make it into the four options.
            val distractors = pool.filter { it.isNotBlank() && it != right }.distinct().let { all ->
                val priority = all.take(if (item is ReviewItem.KanaCard) 2 else 0)
                (priority + (all - priority.toSet()).shuffled(random)).take(3)
            }
            if (distractors.isEmpty()) return null
            val options = (distractors + right).shuffled(random)
            return Choice(options, options.indexOf(right), japanese)
        }
    }
}
