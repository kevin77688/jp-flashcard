package com.kevin77688.jpflashcard.ui.words

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kevin77688.jpflashcard.data.AppContainer
import com.kevin77688.jpflashcard.domain.WordCard
import com.kevin77688.jpflashcard.domain.search
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

@OptIn(SavedStateHandleSaveableApi::class)
class WordsViewModel(private val container: AppContainer, saved: SavedStateHandle) : ViewModel() {
    val settings = container.settings
    val aiFill = container.aiFill

    var query by saved.saveable { mutableStateOf("") }

    /** [total] and [missingMeanings] count the whole list, [shown] only what matches the search. */
    data class UiState(val shown: List<WordCard>, val total: Int, val missingMeanings: Int)

    private fun uiState(words: List<WordCard>, query: String) =
        UiState(words.search(query), words.size, words.count { it.meaning.isBlank() })

    val state = combine(container.words, snapshotFlow { query }, ::uiState)
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), uiState(container.words.value, query))

    fun fillMissingMeanings() = container.fillMissingMeanings()

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { WordsViewModel(container, createSavedStateHandle()) }
        }
    }
}
