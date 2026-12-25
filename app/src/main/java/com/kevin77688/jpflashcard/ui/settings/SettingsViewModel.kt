package com.kevin77688.jpflashcard.ui.settings

import android.app.Activity
import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kevin77688.jpflashcard.data.AppContainer
import com.kevin77688.jpflashcard.data.Settings
import com.kevin77688.jpflashcard.domain.WordCsv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(private val container: AppContainer, private val resolver: ContentResolver) : ViewModel() {
    val settings = container.settings
    val words = container.words
    val systemTts = container.speaker.system.state
    val voicevox = container.speaker.voicevox.status
    val voicevoxBundled = container.speaker.voicevox.bundled
    val email = container.auth.userFlow.map { it?.email.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), container.auth.currentUser?.email.orEmpty())

    // The AI fields as typed; they only take effect when saved.
    var llmBaseUrl by mutableStateOf("")
    var llmApiKey by mutableStateOf("")
    var llmModel by mutableStateOf("")
    var llmTesting by mutableStateOf(false)
        private set
    /** Whether the last save or test worked, and what to say about it. */
    var llmResult by mutableStateOf<Pair<Boolean, String>?>(null)
        private set
    val llmFilledIn get() = llmBaseUrl.isNotBlank() && llmApiKey.isNotBlank() && llmModel.isNotBlank()

    var dataMessage by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            // Read from the store itself: the shared state starts out with defaults.
            val s = container.settingsRepo.settings.first()
            llmBaseUrl = s.llmBaseUrl
            llmApiKey = s.llmApiKey
            llmModel = s.llmModel
        }
    }

    fun update(transform: (Settings) -> Settings) {
        viewModelScope.launch { container.settingsRepo.update(transform) }
    }

    /** Runs in the app's scope, as signing out closes this screen. */
    fun signOut(activity: Activity) {
        container.scope.launch { container.auth.signOut(activity) }
    }

    fun speakSample() = container.speaker.speak("おはようございます", settings.value.speechRate)

    fun saveLlm() {
        update(::withLlmFields)
        llmResult = true to "已儲存"
    }

    fun saveAndTestLlm() {
        update(::withLlmFields)
        llmTesting = true
        llmResult = null
        viewModelScope.launch {
            llmResult = container.llm.ping(withLlmFields(settings.value))
                .fold({ true to "連線成功：$it" }, { false to "失敗：${it.message?.take(160)}" })
            llmTesting = false
        }
    }

    private fun withLlmFields(s: Settings) = s.copy(llmBaseUrl = llmBaseUrl, llmApiKey = llmApiKey, llmModel = llmModel)

    fun exportCsv(uri: Uri) {
        val snapshot = words.value
        viewModelScope.launch {
            dataMessage = runCatching {
                withContext(Dispatchers.IO) {
                    resolver.openOutputStream(uri)!!.use { it.write(WordCsv.export(snapshot).toByteArray()) }
                }
                "已匯出 ${snapshot.size} 個單字"
            }.getOrElse { "匯出失敗：${it.message}" }
        }
    }

    fun importCsv(uri: Uri) {
        viewModelScope.launch {
            dataMessage = runCatching {
                val text = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
                }
                val result = WordCsv.import(text)
                // Skip words that are already in the list (same kanji and kana).
                val existing = words.value.map { it.kanji.orEmpty() to it.kana }.toSet()
                val fresh = result.drafts.filter { (it.kanji to it.kana) !in existing }.distinctBy { it.kanji to it.kana }
                fresh.forEach { container.cards.addWord(it) }
                buildString {
                    append("已匯入 ${fresh.size} 個單字")
                    val dup = result.drafts.size - fresh.size
                    if (dup > 0) append("，$dup 個已經有了")
                    if (result.skipped > 0) append("，${result.skipped} 列沒有讀音所以略過")
                }
            }.getOrElse { "匯入失敗：${it.message}" }
        }
    }

    companion object {
        fun factory(container: AppContainer, resolver: ContentResolver) = viewModelFactory {
            initializer { SettingsViewModel(container, resolver) }
        }
    }
}
