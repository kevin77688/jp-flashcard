package com.kevin77688.jpflashcard.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ReviewSessionTest {
    private val now = 1_000_000_000_000L

    private fun word(id: Int, due: Long = now - id, meaning: String = "意思$id") =
        WordCard(id = "$id", kanji = null, kana = "あ", meaning = meaning, srs = SrsState(due = due, intervalDays = 3.0, reps = 2, lastRating = 4))

    private fun session(count: Int) = ReviewSession((1..count).map { ReviewItem.Word(word(it)) })

    @Test fun forgottenCardReturnsFourCardsLaterAndThenOnlyTomorrow() {
        var s = session(6)
        val first = s.current!!.key
        s = s.rate(1, now)!!.session
        assertEquals(7, s.queue.size)
        assertEquals(first, s.queue[4].key)
        repeat(3) { s = s.rate(4, now)!!.session }
        assertEquals(first, s.current!!.key)
        assertTrue(s.current!!.srs.isRelearning)

        val again = s.rate(5, now)!!
        assertEquals(now + Srs.DAY_MS, again.item.srs.due)
        assertEquals("not queued a third time", 7, again.session.queue.size)
        assertEquals(listOf(1, 1, 0, 3, 0), again.session.tally)
        assertEquals(5, again.session.reviewed)
    }

    @Test fun forgottenLastCardIsShownAgainAtTheEnd() {
        val s = session(1).rate(1, now)!!.session
        assertEquals(1, s.index)
        assertNotNull(s.current)
        val done = s.rate(2, now)!!.session
        assertNull(done.current)
        assertNull(done.rate(3, now))
    }

    @Test fun restoreKeepsOrderAndPosition() {
        val words = (1..5).map { word(it) }
        val before = ReviewSession(words.shuffled(Random(7)).map { ReviewItem.Word(it) }).rate(1, now)!!
        val saved = words.map { w -> if ("w-${w.id}" == before.item.key) w.copy(srs = before.item.srs) else w }
        val after = ReviewSession.restore(before.session.snapshot(), saved, emptyMap())
        assertEquals(before.session.queue.map { it.key }, after.queue.map { it.key })
        assertEquals(before.session.index, after.index)
        assertEquals(before.session.tally, after.tally)
        assertTrue(after.queue[4].srs.isRelearning)
    }

    @Test fun restoreSkipsDeletedWordsWithoutLosingThePlace() {
        val words = (1..4).map { word(it) }
        val s = ReviewSession(words.map { ReviewItem.Word(it) }).rate(4, now)!!.session.rate(4, now)!!.session
        val after = ReviewSession.restore(s.snapshot(), words.drop(1), emptyMap())
        assertEquals("w-3", after.current!!.key)
    }

    @Test fun restoreWorksForKana() {
        val s = ReviewSession(Decks.build(Decks.kana(KanaScript.KATAKANA), emptyList(), emptyMap(), now))
        assertEquals(20, s.queue.size)
        assertEquals(s.queue, ReviewSession.restore(s.snapshot(), emptyList(), emptyMap()).queue)
    }

    @Test fun dueDeckHoldsOnlyDueWordsOldestFirst() {
        val words = listOf(word(1), word(2, due = now + 1), word(3))
        assertEquals(listOf("w-3", "w-1"), Decks.build(Decks.DUE_WORDS, words, emptyMap(), now).map { it.key })
    }

    @Test fun choiceAlwaysContainsTheAnswerOnce() {
        val words = (1..8).map { word(it) }
        val confusable = Decks.build(Decks.CONFUSABLE, words, emptyMap(), now)
        val cases = words.map { ReviewItem.Word(it) to false } + confusable.map { it to true } +
            Decks.build(Decks.kana(KanaScript.HIRAGANA), words, emptyMap(), now).map { it to false }
        for ((item, drill) in cases) repeat(20) { seed ->
            val choice = Choice.build(item, words, drill, Random(seed))!!
            val right = when (item) {
                is ReviewItem.Word -> item.card.shownMeaning
                is ReviewItem.KanaCard -> if (drill) item.sound.text(item.script) else item.sound.romaji
            }
            assertEquals(right, choice.options[choice.answer])
            assertEquals(choice.options.size, choice.options.distinct().size)
            assertEquals(4, choice.options.size)
        }
    }

    @Test fun noChoiceWithoutAMeaningOrOtherWords() {
        assertNull(Choice.build(ReviewItem.Word(word(1, meaning = "")), listOf(word(2)), false))
        assertNull(Choice.build(ReviewItem.Word(word(1)), listOf(word(1)), false))
    }
}
