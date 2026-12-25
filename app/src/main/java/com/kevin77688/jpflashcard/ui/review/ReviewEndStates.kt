package com.kevin77688.jpflashcard.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kevin77688.jpflashcard.ui.theme.JaText
import com.kevin77688.jpflashcard.ui.theme.LocalRatingColors

@Composable
internal fun EmptyState(onClose: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("🎉", fontSize = 56.sp)
        Spacer(Modifier.height(12.dp))
        Text("目前沒有要複習的卡片", style = MaterialTheme.typography.titleLarge)
        Text("晚點再回來，或先新增一些單字", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onClose, shape = RoundedCornerShape(14.dp)) { Text("返回") }
    }
}

@Composable
internal fun DoneState(count: Int, tally: List<Int>, onClose: () -> Unit) {
    val colors = LocalRatingColors.current.colors
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("おつかれさま！", style = JaText.title.copy(fontSize = 34.sp, fontWeight = FontWeight.SemiBold))
        Spacer(Modifier.height(6.dp))
        Text("這一輪複習了 $count 張卡片", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        val max = (tally.maxOrNull() ?: 0).coerceAtLeast(1)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(160.dp)) {
            tally.forEachIndexed { i, n ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$n", style = MaterialTheme.typography.labelLarge)
                    Box(
                        Modifier
                            .width(36.dp)
                            .height((8 + 100 * n / max).dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors[i]),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(ratingLabels[i], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(32.dp))
        Button(onClick = onClose, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(52.dp)) { Text("完成") }
    }
}
