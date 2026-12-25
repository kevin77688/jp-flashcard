package com.kevin77688.jpflashcard.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kevin77688.jpflashcard.ui.LocalContainer
import com.kevin77688.jpflashcard.ui.LocalIsWide

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(wordId: String?, onClose: () -> Unit) {
    val container = LocalContainer.current
    val vm = viewModel<EditorViewModel>(factory = EditorViewModel.factory(wordId, container))
    val settings by vm.settings.collectAsStateWithLifecycle()
    val wide = LocalIsWide.current
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vm.isNew) "新增單字" else "編輯單字") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "關閉") } },
                actions = {
                    if (!vm.isNew) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.DeleteOutline, "刪除") }
                    Button(
                        onClick = {
                            vm.save()
                            onClose()
                        },
                        enabled = vm.canSave,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(end = 12.dp),
                    ) { Text("儲存") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        val inputSection: @Composable () -> Unit = {
            InputSection(
                input = vm.input,
                onInput = { vm.input = it },
                katakana = vm.katakana,
                onKatakana = { vm.katakana = it },
                preview = vm.livePreview,
                onSpeak = vm::speakInput,
            )
        }
        val candidateSection: @Composable () -> Unit = {
            if (vm.converted.isNotBlank()) CandidateSection(vm.converted, vm.candidates, vm.draft, vm::choose)
        }
        val cardSection: @Composable () -> Unit = {
            CardSection(
                draft = vm.draft,
                onDraft = { vm.draft = it },
                kanaOnly = settings.kanaOnly,
                llmConfigured = settings.llmConfigured,
                aiBusy = vm.aiBusy,
                aiError = vm.aiError,
                onAskAi = vm::askAi,
                baseFormHint = vm.baseFormHint,
                onApplyBaseForm = vm::applyBaseForm,
                onSpeak = vm::speakDraft,
            )
        }

        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
            if (wide) {
                Row(
                    Modifier.widthIn(max = 1100.dp).fillMaxSize().padding(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) { inputSection(); candidateSection() }
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) { cardSection() }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    inputSection(); candidateSection(); cardSection()
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("刪除這個單字？") },
            text = { Text("「${vm.draft.kanji.ifBlank { vm.draft.kana }}」和它的複習紀錄會從所有裝置移除。") },
            confirmButton = {
                TextButton(onClick = { vm.delete(); confirmDelete = false; onClose() }) {
                    Text("刪除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
        )
    }
}
