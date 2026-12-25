package com.kevin77688.jpflashcard.ui.review

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.SavedStateHandle
import com.kevin77688.jpflashcard.data.Settings
import com.kevin77688.jpflashcard.domain.Decks
import com.kevin77688.jpflashcard.domain.ReviewItem
import com.kevin77688.jpflashcard.domain.ReviewMode
import com.kevin77688.jpflashcard.domain.WordCard
import com.kevin77688.jpflashcard.ui.theme.JpFlashcardTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * A complete review on made-up words: nothing is saved, so it is safe to rate cards on a real phone.
 * See README for the adb command that opens it.
 */
@Preview
@Composable
fun ReviewPreview() {
    val vm = remember {
        val words = listOf("みず" to "水", "やま" to "山", "かわ" to "河川", "そら" to "天空", "はな" to "花", "ねこ" to "貓")
            .mapIndexed { i, (kana, meaning) -> WordCard(id = "preview-$i", kanji = null, kana = kana, meaning = meaning) }
        val settings = MutableStateFlow(Settings(autoPlay = false, reviewMode = ReviewMode.MEANING_TO_JP))
        val actions = object : ReviewViewModel.Actions {
            override fun save(item: ReviewItem) = Unit
            override fun speak(item: ReviewItem) = Unit
            override suspend fun setMode(mode: ReviewMode) = settings.update { it.copy(reviewMode = mode) }
        }
        ReviewViewModel(Decks.DUE_WORDS, MutableStateFlow(words), MutableStateFlow(emptyMap()), settings, actions, SavedStateHandle())
    }
    JpFlashcardTheme {
        // Sets the text colour, as MainActivity does for the real app.
        Surface(color = MaterialTheme.colorScheme.background) { ReviewContent(vm, onClose = {}) }
    }
}
