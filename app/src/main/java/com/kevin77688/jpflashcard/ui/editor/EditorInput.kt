package com.kevin77688.jpflashcard.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kevin77688.jpflashcard.data.DictEntry
import com.kevin77688.jpflashcard.data.posLabel
import com.kevin77688.jpflashcard.domain.WordDraft
import com.kevin77688.jpflashcard.ui.components.Pill
import com.kevin77688.jpflashcard.ui.components.SectionTitle
import com.kevin77688.jpflashcard.ui.components.SpeakButton
import com.kevin77688.jpflashcard.ui.theme.JaText

@Composable
internal fun InputSection(
    input: String,
    onInput: (String) -> Unit,
    katakana: Boolean,
    onKatakana: (Boolean) -> Unit,
    preview: String,
    onSpeak: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("① 用羅馬拼音輸入讀音")
        OutlinedTextField(
            value = input,
            onValueChange = onInput,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("例如 taberu、watashi、ko-hi-") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                autoCorrectEnabled = false,
                capitalization = KeyboardCapitalization.None,
                imeAction = ImeAction.Done,
            ),
            trailingIcon = {
                SingleChoiceSegmentedButtonRow(Modifier.padding(end = 6.dp).width(112.dp)) {
                    SegmentedButton(selected = !katakana, onClick = { onKatakana(false) }, shape = SegmentedButtonDefaults.itemShape(0, 2), icon = {}) {
                        Text("あ", style = JaText.body)
                    }
                    SegmentedButton(selected = katakana, onClick = { onKatakana(true) }, shape = SegmentedButtonDefaults.itemShape(1, 2), icon = {}) {
                        Text("ア", style = JaText.body)
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
        ) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    preview.ifEmpty { "かな" },
                    style = JaText.large,
                    color = if (preview.isEmpty()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (preview.isNotEmpty()) SpeakButton(onSpeak)
            }
        }
        Text(
            "長音打 -，促音重複子音（gakkou），ん 打 nn 或 n'，小字前加 x（xa → ぁ）",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CandidateSection(converted: String, candidates: List<DictEntry>, draft: WordDraft, onChoose: (DictEntry?) -> Unit) {
    var showAll by remember(converted) { mutableStateOf(false) }
    val shown = if (showAll) candidates else candidates.take(6)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("② 選擇寫法")
        val kanaOnlySelected = draft.kanji.isBlank() && draft.kana == converted
        CandidateCard(selected = kanaOnlySelected, onClick = { onChoose(null) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(converted, style = JaText.title)
                Spacer(Modifier.width(12.dp))
                Pill("只用假名")
            }
        }
        shown.forEach { e ->
            val selected = draft.kana == e.reading && draft.kanji == e.kanji.orEmpty() && !(e.kanji == null && kanaOnlySelected)
            CandidateCard(selected = selected, onClick = { onChoose(e) }) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (e.kanji != null) {
                            Text(e.kanji, style = JaText.title)
                            Spacer(Modifier.width(10.dp))
                            Text(e.reading, style = JaText.body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Text(e.reading, style = JaText.title)
                        }
                        Spacer(Modifier.weight(1f))
                        if (e.common) Pill("常用", container = MaterialTheme.colorScheme.tertiaryContainer, content = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        e.baseForm?.let { Pill("ます形 · 原形 $it") }
                        e.pos.mapNotNull(::posLabel).distinct().take(3).forEach { Pill(it) }
                        if (e.usuallyKana && e.kanji != null) Pill("通常寫假名")
                    }
                    Text(
                        e.gloss.lineSequence().take(2).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (!showAll && candidates.size > shown.size) {
            TextButton(onClick = { showAll = true }) { Text("顯示更多（${candidates.size - shown.size}）") }
        }
        if (candidates.isEmpty()) {
            Text("詞典裡找不到，可以直接用假名或自己填漢字", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CandidateCard(selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) { content() }
    }
}
