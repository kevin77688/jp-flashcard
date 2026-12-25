package com.kevin77688.jpflashcard.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kevin77688.jpflashcard.domain.DisplayMode
import com.kevin77688.jpflashcard.domain.WordDraft
import com.kevin77688.jpflashcard.ui.components.SectionTitle
import com.kevin77688.jpflashcard.ui.components.SpeakButton
import com.kevin77688.jpflashcard.ui.components.WordText
import com.kevin77688.jpflashcard.ui.theme.JaText

@Composable
internal fun CardSection(
    draft: WordDraft,
    onDraft: (WordDraft) -> Unit,
    kanaOnly: Boolean,
    llmConfigured: Boolean,
    aiBusy: Boolean,
    aiError: String?,
    onAskAi: () -> Unit,
    baseFormHint: Pair<String, String>?,
    onApplyBaseForm: () -> Unit,
    onSpeak: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("③ 字卡內容")
        // Live preview of the front of the card.
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(Modifier.fillMaxWidth().heightIn(min = 150.dp).padding(20.dp), contentAlignment = Alignment.Center) {
                if (draft.kana.isBlank()) {
                    Text("先在上面輸入讀音", color = MaterialTheme.colorScheme.outline)
                } else {
                    WordText(
                        draft.kanji.ifBlank { null },
                        draft.kana,
                        if (kanaOnly) DisplayMode.KANA else draft.display,
                        JaText.large.copy(fontSize = 44.sp),
                    )
                    SpeakButton(onSpeak, Modifier.align(Alignment.BottomEnd), size = 40.dp)
                }
            }
        }

        Text("卡片正面顯示", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            DisplayMode.entries.forEachIndexed { i, mode ->
                SegmentedButton(
                    selected = draft.display == mode,
                    onClick = { onDraft(draft.copy(display = mode)) },
                    enabled = mode == DisplayMode.KANA || draft.kanji.isNotBlank(),
                    shape = SegmentedButtonDefaults.itemShape(i, DisplayMode.entries.size),
                ) { Text(mode.label, maxLines = 1) }
            }
        }
        if (kanaOnly) {
            Text("目前在設定裡開啟了「全部只顯示假名」", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Field("漢字（可留空）", draft.kanji, { onDraft(draft.copy(kanji = it)) }, Modifier.weight(1f), japanese = true)
            Field("讀音（假名）", draft.kana, { onDraft(draft.copy(kana = it)) }, Modifier.weight(1f), japanese = true)
        }

        AnimatedVisibility(baseFormHint != null) {
            baseFormHint?.let { (form, reading) ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "這看起來是「$form${if (reading.isNotBlank() && reading != form) "（$reading）" else ""}」的變化形",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onApplyBaseForm) { Text("改存原形") }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("中文意思", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                if (llmConfigured) {
                    FilledTonalButton(onClick = onAskAi, enabled = !aiBusy && draft.kana.isNotBlank(), shape = RoundedCornerShape(12.dp)) {
                        if (aiBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (aiBusy) "AI 查詢中…" else "AI 填入")
                    }
                }
            }
            Field("例如：吃；食用", draft.meaning, { onDraft(draft.copy(meaning = it)) }, Modifier.fillMaxWidth(), label = false, big = true)
            aiError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            if (!llmConfigured) {
                Text("在「設定」填入 AI 的 Base URL / API Key，就能自動填中文意思", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (draft.meaningEn.isNotBlank()) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("詞典（英文）", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(draft.meaningEn.replace("\n", "\n· ").let { "· $it" }, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Field("備註（例句、用法…）", draft.note, { onDraft(draft.copy(note = it)) }, Modifier.fillMaxWidth(), singleLine = false)
    }
}

@Composable
private fun Field(
    hint: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier,
    japanese: Boolean = false,
    label: Boolean = true,
    singleLine: Boolean = true,
    big: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        label = if (label) ({ Text(hint) }) else null,
        placeholder = if (!label) ({ Text(hint) }) else null,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        textStyle = when {
            japanese -> JaText.body
            big -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal)
            else -> MaterialTheme.typography.bodyLarge
        },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
    )
}
