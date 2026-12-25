package com.kevin77688.jpflashcard.ui.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kevin77688.jpflashcard.data.AppContainer
import com.kevin77688.jpflashcard.data.Settings
import com.kevin77688.jpflashcard.domain.Choice
import com.kevin77688.jpflashcard.domain.Decks
import com.kevin77688.jpflashcard.domain.ReviewItem
import com.kevin77688.jpflashcard.domain.ReviewMode
import com.kevin77688.jpflashcard.domain.ReviewSession
import com.kevin77688.jpflashcard.domain.SrsState
import com.kevin77688.jpflashcard.domain.WordCard
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Runs one review round. The rules live in [ReviewSession]; this adds time, sound, saving and the flip. */
class ReviewViewModel(
    private val deck: String,
    /** Null until loaded: a deck built too early would look like there is nothing to review. */
    private val words: StateFlow<List<WordCard>?>,
    private val kanaProgress: StateFlow<Map<String, SrsState>?>,
    val settings: StateFlow<Settings>,
    private val actions: Actions,
    private val saved: SavedStateHandle,
) : ViewModel() {

    /** What a review does to the rest of the app. */
    interface Actions {
        fun save(item: ReviewItem)
        fun speak(item: ReviewItem)
        suspend fun setMode(mode: ReviewMode)
    }

    data class UiState(
        val session: ReviewSession,
        val mode: ReviewMode,
        val choice: Choice?,
        val speakOnFront: Boolean,
        val flipped: Boolean = false,
        val picked: Int? = null,
    )

    val confusableDeck = deck == Decks.CONFUSABLE

    private val _state = MutableStateFlow<UiState?>(null)
    val state: StateFlow<UiState?> = _state

    private var autoFlip: Job? = null

    init {
        viewModelScope.launch {
            val words = words.filterNotNull().first()
            val progress = kanaProgress.filterNotNull().first()
            val session = savedSnapshot()?.let { ReviewSession.restore(it, words, progress) }
                ?: ReviewSession(Decks.build(deck, words, progress, System.currentTimeMillis()))
            settings.map { if (confusableDeck) ReviewMode.CHOICE else it.reviewMode }.distinctUntilChanged().collect { mode ->
                ask(_state.value?.session ?: session, mode)
            }
        }
    }

    /** Shows the session's current card from the front. */
    private fun ask(session: ReviewSession, mode: ReviewMode) {
        autoFlip?.cancel()
        saveSnapshot(session.snapshot())
        val item = session.current
        val speakOnFront = item?.speaksOnFront(mode, confusableDeck) == true
        _state.value = UiState(
            session = session,
            mode = mode,
            choice = item?.takeIf { mode == ReviewMode.CHOICE }?.let { Choice.build(it, words.value.orEmpty(), confusableDeck) },
            speakOnFront = speakOnFront,
        )
        if (mode == ReviewMode.LISTENING || confusableDeck || (speakOnFront && settings.value.autoPlay)) speak()
    }

    fun flip() {
        val s = _state.value ?: return
        // In multiple choice the card stays shut until an option is picked.
        if (s.choice != null && s.picked == null) return
        setFlipped(!s.flipped)
    }

    private fun setFlipped(flipped: Boolean) {
        val s = _state.value ?: return
        if (s.flipped == flipped) return
        autoFlip?.cancel()
        _state.value = s.copy(flipped = flipped)
        if (flipped && !s.speakOnFront && settings.value.autoPlay) speak()
    }

    fun pick(option: Int) {
        val s = _state.value ?: return
        if (s.picked != null) return
        _state.value = s.copy(picked = option)
        // Leave the right answer in view for a moment; the next card or a mode change cancels this.
        autoFlip = viewModelScope.launch {
            delay(650)
            setFlipped(true)
        }
    }

    fun rate(rating: Int) {
        val s = _state.value ?: return
        val rated = s.session.rate(rating, System.currentTimeMillis()) ?: return
        actions.save(rated.item)
        ask(rated.session, s.mode)
    }

    fun setMode(mode: ReviewMode) {
        viewModelScope.launch { actions.setMode(mode) }
    }

    fun speak() {
        _state.value?.session?.current?.let(actions::speak)
    }

    private fun saveSnapshot(s: ReviewSession.Snapshot) {
        saved[KEYS] = ArrayList(s.keys)
        saved[INDEX] = s.index
        saved[TALLY] = s.tally.toIntArray()
    }

    private fun savedSnapshot(): ReviewSession.Snapshot? {
        val keys = saved.get<ArrayList<String>>(KEYS) ?: return null
        return ReviewSession.Snapshot(keys, saved[INDEX] ?: 0, saved.get<IntArray>(TALLY)?.toList() ?: List(5) { 0 })
    }

    companion object {
        private const val KEYS = "review_keys"
        private const val INDEX = "review_index"
        private const val TALLY = "review_tally"

        fun factory(deck: String, c: AppContainer) = viewModelFactory {
            initializer {
                val actions = object : Actions {
                    override fun save(item: ReviewItem) = when (item) {
                        is ReviewItem.Word -> c.cards.saveWordReview(item.card.id, item.srs)
                        is ReviewItem.KanaCard -> c.cards.saveKanaReview(item.key, item.srs)
                    }
                    override fun speak(item: ReviewItem) = c.speaker.speak(item.speech, c.settings.value.speechRate, item.written)
                    override suspend fun setMode(mode: ReviewMode) = c.settingsRepo.update { it.copy(reviewMode = mode) }
                }
                ReviewViewModel(deck, c.loadedWords, c.loadedKanaProgress, c.settings, actions, createSavedStateHandle())
            }
        }
    }
}
