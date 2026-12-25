package com.kevin77688.jpflashcard.ui.review

import androidx.lifecycle.SavedStateHandle
import com.kevin77688.jpflashcard.data.Settings
import com.kevin77688.jpflashcard.domain.Decks
import com.kevin77688.jpflashcard.domain.ReviewItem
import com.kevin77688.jpflashcard.domain.ReviewMode
import com.kevin77688.jpflashcard.domain.WordCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val cards = (1..6).map { WordCard(id = "$it", kanji = null, kana = "あ", meaning = "意思$it") }
    private val words = MutableStateFlow<List<WordCard>?>(cards)
    private val settings = MutableStateFlow(Settings(autoPlay = false, reviewMode = ReviewMode.CHOICE))
    private val savedItems = mutableListOf<ReviewItem>()
    private val actions = object : ReviewViewModel.Actions {
        override fun save(item: ReviewItem) { savedItems += item }
        override fun speak(item: ReviewItem) = Unit
        override suspend fun setMode(mode: ReviewMode) = settings.update { it.copy(reviewMode = mode) }
    }

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) =
        ReviewViewModel(Decks.DUE_WORDS, words, MutableStateFlow(emptyMap()), settings, actions, handle)
            .also { dispatcher.scheduler.runCurrent() }

    private val ReviewViewModel.ui get() = state.value!!

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun waitsForWordsInsteadOfShowingAnEmptyDeck() {
        words.value = null
        val vm = viewModel()
        assertNull(vm.state.value)
        words.value = cards
        dispatcher.scheduler.runCurrent()
        assertEquals(6, vm.ui.session.queue.size)
    }

    @Test fun pickedOptionFlipsTheCardAfterAMoment() {
        val vm = viewModel()
        vm.flip()
        assertFalse("shut until an option is picked", vm.ui.flipped)
        vm.pick(0)
        assertFalse(vm.ui.flipped)
        dispatcher.scheduler.advanceTimeBy(651)
        assertTrue(vm.ui.flipped)
    }

    @Test fun ratingBeforeTheDelayedFlipDoesNotFlipTheNextCard() {
        val vm = viewModel()
        vm.pick(0)
        vm.flip()
        vm.rate(4)
        dispatcher.scheduler.advanceTimeBy(5_000)
        assertEquals(1, vm.ui.session.index)
        assertFalse(vm.ui.flipped)
    }

    @Test fun changingModeCancelsTheDelayedFlip() {
        val vm = viewModel()
        vm.pick(0)
        vm.setMode(ReviewMode.MEANING_TO_JP)
        dispatcher.scheduler.advanceTimeBy(5_000)
        assertEquals(ReviewMode.MEANING_TO_JP, vm.ui.mode)
        assertFalse(vm.ui.flipped)
    }

    @Test fun continuesWhereItWasAfterTheAppIsKilled() {
        val handle = SavedStateHandle()
        val before = viewModel(handle).apply { rate(1); rate(4) }
        // The ratings reached the database, so those words are no longer due.
        words.value = cards.map { c -> savedItems.lastOrNull { it.key == "w-${c.id}" }?.let { c.copy(srs = it.srs) } ?: c }
        val after = viewModel(handle)
        assertEquals(before.ui.session.queue.map { it.key }, after.ui.session.queue.map { it.key })
        assertEquals(2, after.ui.session.index)
        assertEquals(2, after.ui.session.reviewed)
    }
}
