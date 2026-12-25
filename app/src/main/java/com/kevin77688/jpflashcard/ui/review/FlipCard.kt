package com.kevin77688.jpflashcard.ui.review

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kevin77688.jpflashcard.data.posLabel
import com.kevin77688.jpflashcard.domain.DisplayMode
import com.kevin77688.jpflashcard.domain.Kana
import com.kevin77688.jpflashcard.domain.KanaScript
import com.kevin77688.jpflashcard.domain.ReviewItem
import com.kevin77688.jpflashcard.domain.ReviewMode
import com.kevin77688.jpflashcard.ui.components.Pill
import com.kevin77688.jpflashcard.ui.components.SpeakButton
import com.kevin77688.jpflashcard.ui.components.WordText
import com.kevin77688.jpflashcard.ui.theme.JaText

@Composable
internal fun FlipCard(
    item: ReviewItem,
    mode: ReviewMode,
    flipped: Boolean,
    kanaOnly: Boolean,
    showSpeakOnFront: Boolean,
    soundPrompt: Boolean,
    onFlip: () -> Unit,
    onSpeak: () -> Unit,
    modifier: Modifier,
) {
    val rotation by animateFloatAsState(if (flipped) 180f else 0f, tween(420), label = "flip")
    val showBack = rotation > 90f
    Box(
        modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .shadow(10.dp, RoundedCornerShape(32.dp))
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onFlip),
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer { rotationY = if (showBack) 180f else 0f },
        ) {
            // Washi accent strip along the top edge.
            Box(Modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = if (showBack) 0.25f else 0.9f)))
            if (showBack) CardBack(item, onSpeak) else CardFront(item, mode, kanaOnly, soundPrompt, onSpeak)
            if (showBack || (showSpeakOnFront && mode != ReviewMode.LISTENING)) {
                SpeakButton(onSpeak, Modifier.align(Alignment.TopEnd).padding(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardFront(item: ReviewItem, mode: ReviewMode, kanaOnly: Boolean, soundPrompt: Boolean, onSpeak: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val hint = when {
            // 易混字: the glyph is the answer, so the prompt is only its sound and romaji.
            soundPrompt && item is ReviewItem.KanaCard -> {
                Text(item.sound.romaji, style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary)
                Text(if (item.script == KanaScript.HIRAGANA) "平假名" else "片假名", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                "哪一個才是這個音？"
            }
            mode == ReviewMode.LISTENING -> {
                // Only the sound: a big replay button instead of any text.
                FilledTonalIconButton(onClick = onSpeak, modifier = Modifier.size(120.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, "再聽一次", Modifier.size(56.dp))
                }
                "聽聽看，想一想是哪個字；點卡片翻面"
            }
            mode == ReviewMode.MEANING_TO_JP -> when (item) {
                is ReviewItem.Word -> {
                    Text(
                        item.card.shownMeaning.ifBlank { "（還沒有意思，先看讀音）" },
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center,
                    )
                    if (item.card.pos.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                            item.card.pos.mapNotNull(::posLabel).distinct().take(3).forEach { Pill(it) }
                        }
                    }
                    "日文怎麼說？想好再點卡片翻面"
                }
                is ReviewItem.KanaCard -> {
                    Text(item.sound.romaji, style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary)
                    Text(if (item.script == KanaScript.HIRAGANA) "平假名" else "片假名", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    "寫得出來嗎？想好再點卡片翻面"
                }
            }
            else -> {
                when (item) {
                    is ReviewItem.Word -> WordText(
                        item.card.kanji, item.card.kana, item.card.effectiveDisplay(kanaOnly),
                        JaText.display.copy(fontSize = if (item.card.written.length > 5) 48.sp else 64.sp),
                    )
                    is ReviewItem.KanaCard -> Text(item.sound.text(item.script), style = JaText.display.copy(fontSize = 120.sp))
                }
                when {
                    mode == ReviewMode.CHOICE && item is ReviewItem.KanaCard -> "選出正確的讀音"
                    mode == ReviewMode.CHOICE -> "選出正確的意思"
                    item is ReviewItem.KanaCard -> "想一想怎麼唸，再點卡片翻面"
                    else -> "想一想意思，再點卡片翻面"
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardBack(item: ReviewItem, onSpeak: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        when (item) {
            is ReviewItem.Word -> {
                val c = item.card
                WordText(c.kanji, c.kana, if (c.kanji.isNullOrBlank()) DisplayMode.KANA else DisplayMode.FURIGANA, JaText.large)
                Text(c.romaji, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.widthIn(max = 240.dp), color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    c.meaning.ifBlank { "（還沒有中文意思）" },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    textAlign = TextAlign.Center,
                )
                if (c.pos.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                        c.pos.mapNotNull(::posLabel).distinct().take(3).forEach { Pill(it) }
                    }
                }
                if (c.meaningEn.isNotBlank()) {
                    Text(
                        c.meaningEn.lineSequence().take(2).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                if (c.note.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Text(c.note, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                    }
                }
            }
            is ReviewItem.KanaCard -> {
                Text(item.sound.text(item.script), style = JaText.display.copy(fontSize = 72.sp))
                Text(item.sound.romaji, style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary)
                val other = if (item.script == KanaScript.HIRAGANA) item.sound.katakana else item.sound.hiragana
                Text("${if (item.script == KanaScript.HIRAGANA) "片假名" else "平假名"}：$other", style = JaText.body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val text = item.sound.text(item.script)
                Kana.confusables.firstOrNull { it.first == text || it.second == text }?.let { (a, b) ->
                    val twin = if (a == text) b else a
                    Pill("小心別和「$twin」搞混", container = MaterialTheme.colorScheme.primaryContainer, content = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}
