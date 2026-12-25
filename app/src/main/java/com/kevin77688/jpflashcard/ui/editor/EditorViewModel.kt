package com.kevin77688.jpflashcard.ui.editor

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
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
import com.kevin77688.jpflashcard.data.DictEntry
import com.kevin77688.jpflashcard.domain.DisplayMode
import com.kevin77688.jpflashcard.domain.Romaji
import com.kevin77688.jpflashcard.domain.WordDraft
import com.kevin77688.jpflashcard.domain.toDraft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

/** Adds a word ([wordId] null) or edits an existing one. Nothing is stored until [save]. */
@OptIn(SavedStateHandleSaveableApi::class)
class EditorViewModel(private val wordId: String?, private val container: AppContainer, saved: SavedStateHandle) : ViewModel() {
    val settings = container.settings

    // Saved, so a half-filled card survives split-screen and the app being killed.
    var input by saved.saveable { mutableStateOf("") }
    var katakana by saved.saveable { mutableStateOf(false) }
    var draft by saved.saveable(stateSaver = WordDraftSaver) { mutableStateOf(WordDraft()) }
    private var loaded by saved.saveable { mutableStateOf(wordId == null) }

    var candidates by mutableStateOf<List<DictEntry>>(emptyList())
        private set
    var aiBusy by mutableStateOf(false)
        private set
    var aiError by mutableStateOf<String?>(null)
        private set
    /** Dictionary form and reading suggested by the AI when the word looks conjugated. */
    var baseFormHint by mutableStateOf<Pair<String, String>?>(null)
        private set

    val isNew = wordId == null
    val canSave get() = draft.kana.isNotBlank() && loaded

    private val typingRomaji get() = input.any { it in 'a'..'z' || it in 'A'..'Z' }
    val livePreview get() = if (typingRomaji) Romaji.toKana(input, katakana, final = false) else input
    val converted get() = if (typingRomaji) Romaji.toKana(input, katakana, final = true) else input.trim()

    init {
        if (!loaded) viewModelScope.launch {
            draft = container.words.mapNotNull { words -> words.firstOrNull { it.id == wordId } }.first().toDraft()
            loaded = true
        }
        viewModelScope.launch {
            snapshotFlow { converted }.collectLatest { text ->
                if (text.isBlank()) { candidates = emptyList(); return@collectLatest }
                delay(180)
                candidates = try {
                    container.dictionary.search(text, limit = 30)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Dictionary search failed", e)
                    emptyList()
                }
            }
        }
    }

    fun askAi() {
        val d = draft
        val s = settings.value
        if (!s.llmConfigured || d.kana.isBlank()) return
        aiBusy = true
        aiError = null
        viewModelScope.launch {
            container.llm.suggest(s, d.kanji.ifBlank { d.kana }, d.kana, d.meaningEn)
                .onSuccess { r ->
                    draft = draft.copy(
                        meaning = r.meaning.ifBlank { draft.meaning },
                        note = draft.note.ifBlank { r.note },
                    )
                    val form = r.dictionaryForm
                    if (form != null && form != d.kanji && form != d.kana) baseFormHint = form to (r.dictionaryReading ?: "")
                }
                .onFailure { aiError = "AI 沒有回應：${it.message?.take(120)}" }
            aiBusy = false
        }
    }

    /** Fills the card from a dictionary entry, or from the typed kana alone when [entry] is null. */
    fun choose(entry: DictEntry?) {
        draft = if (entry == null) {
            // Kana only, but keep the dictionary's English gloss as a hint for the AI and the card back.
            val same = candidates.firstOrNull { it.reading == converted }
            draft.copy(kanji = "", kana = converted, display = DisplayMode.KANA, meaningEn = same?.gloss.orEmpty(), pos = same?.pos.orEmpty())
        } else {
            draft.copy(
                kanji = entry.kanji.orEmpty(),
                kana = entry.reading,
                meaningEn = entry.gloss,
                pos = entry.pos,
                display = if (entry.kanji == null || entry.usuallyKana) DisplayMode.KANA else DisplayMode.FURIGANA,
            )
        }
        baseFormHint = null
        speakDraft()
        if (draft.meaning.isBlank()) askAi()
    }

    fun applyBaseForm() {
        baseFormHint?.let { (form, reading) ->
            val isKana = Romaji.isKana(form)
            draft = draft.copy(
                kanji = if (isKana) "" else form,
                kana = reading.ifBlank { if (isKana) form else draft.kana },
                display = if (isKana) DisplayMode.KANA else draft.display,
            )
        }
        baseFormHint = null
    }

    fun speakInput() = container.speaker.speak(converted, settings.value.speechRate)

    fun speakDraft() = container.speaker.speak(draft.kana, settings.value.speechRate, draft.kanji)

    fun save() {
        if (wordId == null) container.cards.addWord(draft) else container.cards.updateWord(wordId, draft)
    }

    fun delete() {
        wordId?.let(container.cards::deleteWord)
    }

    companion object {
        private const val TAG = "Editor"

        fun factory(wordId: String?, container: AppContainer) = viewModelFactory {
            initializer { EditorViewModel(wordId, container, createSavedStateHandle()) }
        }
    }
}

private val WordDraftSaver = listSaver<WordDraft, Any>(
    save = { listOf(it.kanji, it.kana, it.meaning, it.meaningEn, it.pos.joinToString(","), it.display.name, it.note) },
    restore = {
        WordDraft(
            kanji = it[0] as String,
            kana = it[1] as String,
            meaning = it[2] as String,
            meaningEn = it[3] as String,
            pos = (it[4] as String).split(',').filter(String::isNotBlank),
            display = DisplayMode.valueOf(it[5] as String),
            note = it[6] as String,
        )
    },
)
