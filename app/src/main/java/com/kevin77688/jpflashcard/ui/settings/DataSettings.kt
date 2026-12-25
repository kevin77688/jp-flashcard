package com.kevin77688.jpflashcard.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

/** CSV export/import through the system file picker (Drive, Downloads, …). */
@Composable
internal fun DataGroup(vm: SettingsViewModel) {
    val words by vm.words.collectAsStateWithLifecycle()
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri -> uri?.let(vm::exportCsv) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(vm::importCsv) }

    Group("資料") {
        Text(
            "CSV 欄位：kanji, kana, meaning, meaning_en, display, note, pos。自己做的表格只要有 kana（可以打羅馬拼音）就能匯入，複習進度不會匯出。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(onClick = { exporter.launch("jp-flashcard-words.csv") }, enabled = words.isNotEmpty(), shape = RoundedCornerShape(12.dp)) { Text("匯出 CSV") }
            OutlinedButton(onClick = { importer.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel")) }, shape = RoundedCornerShape(12.dp)) { Text("匯入 CSV") }
        }
        vm.dataMessage?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
    }
}
