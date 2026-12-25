package com.kevin77688.jpflashcard.domain

/** One card in a review session: a word or a kana. */
sealed interface ReviewItem {
    /** Stable id, also used to restore a session. */
    val key: String
    val srs: SrsState
    val speech: String
    val written: String? get() = null

    fun withSrs(srs: SrsState): ReviewItem

    data class Word(val card: WordCard, override val srs: SrsState = card.srs) : ReviewItem {
        override val key get() = "w-${card.id}"
        override val speech get() = card.kana
        override val written get() = card.kanji
        override fun withSrs(srs: SrsState) = copy(srs = srs)
    }

    data class KanaCard(val sound: KanaSound, val script: KanaScript, override val srs: SrsState) : ReviewItem {
        override val key get() = sound.cardId(script)
        override val speech get() = sound.hiragana
        override fun withSrs(srs: SrsState) = copy(srs = srs)
    }

    /**
     * Whether playing the sound on the front keeps the answer hidden: a kana's sound *is* its answer,
     * and in 意→日 the reading is the answer too.
     */
    fun speaksOnFront(mode: ReviewMode, confusableDeck: Boolean): Boolean = when {
        mode == ReviewMode.LISTENING || confusableDeck -> true
        mode == ReviewMode.MEANING_TO_JP -> false
        else -> this is Word
    }
}
