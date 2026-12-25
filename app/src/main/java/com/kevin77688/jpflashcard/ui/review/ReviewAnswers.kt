package com.kevin77688.jpflashcard.ui.review

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kevin77688.jpflashcard.domain.Choice
import com.kevin77688.jpflashcard.domain.Srs
import com.kevin77688.jpflashcard.domain.SrsState
import com.kevin77688.jpflashcard.ui.theme.JaText
import com.kevin77688.jpflashcard.ui.theme.LocalRatingColors

internal val ratingLabels = listOf("忘了", "模糊", "想一下", "記得", "秒答")

@Composable
internal fun ChoiceGrid(choice: Choice, picked: Int?, onPick: (Int) -> Unit) {
    val good = MaterialTheme.colorScheme.tertiary
    val bad = MaterialTheme.colorScheme.error
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        choice.options.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(if (choice.japanese) 76.dp else 68.dp)) {
                pair.forEachIndexed { col, text ->
                    val i = row * 2 + col
                    val tint = when {
                        picked == null -> null
                        i == choice.answer -> good
                        i == picked -> bad
                        else -> null
                    }
                    OutlinedButton(
                        onClick = { if (picked == null) onPick(i) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(if (tint != null) 2.dp else 1.dp, tint ?: MaterialTheme.colorScheme.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = tint?.copy(alpha = 0.14f) ?: MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Text(
                            text,
                            style = if (choice.japanese) JaText.title.copy(fontSize = 32.sp) else MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChoiceResult(choice: Choice, picked: Int) {
    val right = picked == choice.answer
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = (if (right) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error).copy(alpha = 0.14f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            if (right) "答對了！依照你的把握程度評分" else "選了「${choice.options[picked]}」，正確答案是「${choice.options[choice.answer]}」",
            style = MaterialTheme.typography.titleSmall,
            color = if (right) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
internal fun RatingBar(state: SrsState, onRate: (Int) -> Unit) {
    val colors = LocalRatingColors.current.colors
    val now = remember(state) { System.currentTimeMillis() }
    val options = if (state.isRelearning) listOf(1 to "還是忘了", 2 to "明天再背") else ratingLabels.mapIndexed { i, label -> i + 1 to label }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (state.isRelearning) "剛剛忘了，這次想起來了嗎？" else "有多熟？",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(84.dp)) {
            options.forEach { (r, label) ->
                val color = colors[r - 1]
                Surface(
                    onClick = { onRate(r) },
                    shape = RoundedCornerShape(18.dp),
                    color = color.copy(alpha = 0.14f),
                    contentColor = color,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        if (!state.isRelearning) Text("$r", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text(label, style = if (state.isRelearning) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge)
                        Text(Srs.previewLabel(state, r, now), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
