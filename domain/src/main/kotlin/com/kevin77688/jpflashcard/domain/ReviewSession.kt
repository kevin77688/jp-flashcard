package com.kevin77688.jpflashcard.domain

/** The queue of one review round and how far it has got. Immutable: [rate] returns the next state. */
data class ReviewSession(
    val queue: List<ReviewItem>,
    val index: Int = 0,
    /** How many cards got each rating, 1 first. */
    val tally: List<Int> = List(5) { 0 },
) {
    val current: ReviewItem? get() = queue.getOrNull(index)
    val reviewed: Int get() = tally.sum()

    /** The session after a rating, and the rated card with its new schedule (to be saved). */
    data class Rated(val session: ReviewSession, val item: ReviewItem)

    fun rate(rating: Int, now: Long): Rated? {
        val item = current ?: return null
        val rated = item.withSrs(Srs.review(item.srs, rating, now))
        val nextQueue = if (rated.srs.isRelearning) {
            // Bring a forgotten card back a few cards later in this session.
            queue.toMutableList().apply { add(minOf(index + REPEAT_AFTER, size), rated) }
        } else {
            queue
        }
        val slot = rated.srs.lastRating - 1
        return Rated(
            ReviewSession(nextQueue, index + 1, tally.mapIndexed { i, n -> if (i == slot) n + 1 else n }),
            rated,
        )
    }

    /** What has to survive the app being killed; the cards themselves are looked up again. */
    data class Snapshot(val keys: List<String>, val index: Int, val tally: List<Int>)

    fun snapshot() = Snapshot(queue.map { it.key }, index, tally)

    companion object {
        const val REPEAT_AFTER = 4

        /** Rebuilds a session from its snapshot, leaving out words that were deleted meanwhile. */
        fun restore(snapshot: Snapshot, words: List<WordCard>, progress: Map<String, SrsState>): ReviewSession {
            val byKey = HashMap<String, ReviewItem>()
            words.forEach { w -> ReviewItem.Word(w).let { byKey[it.key] = it } }
            for (script in KanaScript.entries) for (sound in Kana.all) {
                val key = sound.cardId(script)
                byKey[key] = ReviewItem.KanaCard(sound, script, progress[key] ?: SrsState())
            }
            return ReviewSession(
                queue = snapshot.keys.mapNotNull { byKey[it] },
                index = snapshot.keys.take(snapshot.index).count { it in byKey },
                tally = snapshot.tally,
            )
        }
    }
}
