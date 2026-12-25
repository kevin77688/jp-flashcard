package com.kevin77688.jpflashcard.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kevin77688.jpflashcard.data.AppContainer
import com.kevin77688.jpflashcard.domain.SrsState
import com.kevin77688.jpflashcard.domain.WordCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(container: AppContainer) : ViewModel() {
    val settings = container.settings

    data class UiState(
        /** When this was worked out; what counts as due depends on it. */
        val now: Long,
        val dueWords: Int,
        val masteredWords: Int,
        val totalWords: Int,
        val recentWords: List<WordCard>,
        val kanaProgress: Map<String, SrsState>,
    )

    private fun uiState(words: List<WordCard>, kana: Map<String, SrsState>, now: Long) = UiState(
        now = now,
        dueWords = words.count { it.srs.due <= now },
        masteredWords = words.count { it.srs.intervalDays >= 21 },
        totalWords = words.size,
        recentWords = words.take(8),
        kanaProgress = kana,
    )

    /** Cards fall due as time passes. Only runs while the screen is visible, so it also ticks on return. */
    private val minutes = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000)
        }
    }

    val state = combine(container.words, container.kanaProgress, minutes) { words, kana, _ ->
        uiState(words, kana, System.currentTimeMillis())
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(),
        uiState(container.words.value, container.kanaProgress.value, System.currentTimeMillis()),
    )

    companion object {
        fun factory(container: AppContainer) = viewModelFactory { initializer { HomeViewModel(container) } }
    }
}
