package com.kevin77688.jpflashcard.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kevin77688.jpflashcard.domain.ReviewMode
import com.kevin77688.jpflashcard.domain.ReviewSession
import com.kevin77688.jpflashcard.ui.LocalContainer
import com.kevin77688.jpflashcard.ui.LocalIsWide

@Composable
fun ReviewScreen(deck: String, onClose: () -> Unit) {
    val container = LocalContainer.current
    val vm = viewModel<ReviewViewModel>(factory = ReviewViewModel.factory(deck, container))
    ReviewContent(vm, onClose)
}

/** The review itself, without the app container, so the debug preview can run it on made-up cards. */
@Composable
internal fun ReviewContent(vm: ReviewViewModel, onClose: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val wide = LocalIsWide.current

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 760.dp).fillMaxSize().padding(horizontal = if (wide) 32.dp else 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val s = state
            Header(s?.session, onClose)
            // Null only until the words have been read from the local cache.
            if (s == null) return@Column
            val current = s.session.current
            if (vm.confusableDeck) {
                Text("易混字：聽發音，選出正確的字", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (current != null) {
                ModeSelector(s.mode, vm::setMode)
            }

            when {
                s.session.queue.isEmpty() -> EmptyState(onClose)
                current == null -> DoneState(s.session.reviewed, s.session.tally, onClose)
                else -> {
                    // A new card per position: reusing it would animate the flip back while already
                    // showing the next card's answer. The item key won't do, as forgotten cards return.
                    key(s.session.index) {
                        FlipCard(
                            item = current,
                            mode = s.mode,
                            flipped = s.flipped,
                            kanaOnly = settings.kanaOnly,
                            showSpeakOnFront = s.speakOnFront,
                            soundPrompt = vm.confusableDeck,
                            onFlip = vm::flip,
                            onSpeak = vm::speak,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                    when {
                        s.choice != null && !s.flipped -> ChoiceGrid(s.choice, s.picked, vm::pick)
                        s.flipped -> {
                            if (s.choice != null && s.picked != null) ChoiceResult(s.choice, s.picked)
                            RatingBar(current.srs, vm::rate)
                        }
                        else -> Button(
                            onClick = vm::flip,
                            modifier = Modifier.fillMaxWidth().height(64.dp),
                            shape = RoundedCornerShape(18.dp),
                        ) { Text("翻面看答案", style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(session: ReviewSession?, onClose: () -> Unit) {
    val index = session?.index ?: 0
    val size = session?.queue?.size ?: 0
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "結束") }
        Spacer(Modifier.width(8.dp))
        LinearProgressIndicator(
            progress = { if (size == 0) (if (session == null) 0f else 1f) else index.toFloat() / size },
            modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            drawStopIndicator = {},
        )
        Spacer(Modifier.width(12.dp))
        Text(
            if (session == null) "" else "${minOf(index + 1, size)} / $size",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ModeSelector(mode: ReviewMode, onChange: (ReviewMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ReviewMode.entries.forEachIndexed { i, m ->
            SegmentedButton(
                selected = mode == m,
                onClick = { onChange(m) },
                shape = SegmentedButtonDefaults.itemShape(i, ReviewMode.entries.size),
                icon = {},
            ) { Text(m.label, maxLines = 1) }
        }
    }
}
