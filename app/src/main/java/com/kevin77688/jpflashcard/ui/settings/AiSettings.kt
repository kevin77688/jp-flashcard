package com.kevin77688.jpflashcard.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

@Composable
internal fun LlmGroup(vm: SettingsViewModel) {
    var showKey by remember { mutableStateOf(false) }

    Group("AI 輔助（OpenAI 相容 API）") {
        Text(
            "用來自動填入繁體中文意思、判斷變化形的原形。API Key 只存在這台裝置。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            vm.llmBaseUrl, { vm.llmBaseUrl = it }, Modifier.fillMaxWidth(),
            label = { Text("Base URL") }, placeholder = { Text("https://api.deepseek.com") }, singleLine = true,
            shape = RoundedCornerShape(14.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
        )
        OutlinedTextField(
            vm.llmApiKey, { vm.llmApiKey = it }, Modifier.fillMaxWidth(),
            label = { Text("API Key") }, singleLine = true, shape = RoundedCornerShape(14.dp),
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            trailingIcon = {
                IconButton(onClick = { showKey = !showKey }) {
                    Icon(if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (showKey) "隱藏" else "顯示")
                }
            },
        )
        OutlinedTextField(
            vm.llmModel, { vm.llmModel = it }, Modifier.fillMaxWidth(),
            label = { Text("Model ID") }, placeholder = { Text("deepseek-chat") }, singleLine = true,
            shape = RoundedCornerShape(14.dp), keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(
                onClick = vm::saveLlm,
                shape = RoundedCornerShape(12.dp),
            ) { Text("儲存") }
            OutlinedButton(
                onClick = vm::saveAndTestLlm,
                enabled = !vm.llmTesting && vm.llmFilledIn,
                shape = RoundedCornerShape(12.dp),
            ) {
                if (vm.llmTesting) { CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)) }
                Text("儲存並測試")
            }
        }
        vm.llmResult?.let { (ok, msg) ->
            Text(msg, style = MaterialTheme.typography.bodySmall, color = if (ok) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error)
        }
    }
}
