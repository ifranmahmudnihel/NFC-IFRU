package com.nfc.ifru

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun DebugLogScreen(onBack: () -> Unit) {
    var entries by remember { mutableStateOf(AppGraph.logs.all()) }
    var crashText by remember { mutableStateOf(AppGraph.logs.crashText()) }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Debug Log", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary)
            TextButton(onClick = onBack) { Text("Back") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = {
                entries = AppGraph.logs.all()
                crashText = AppGraph.logs.crashText()
            }) { Text("Refresh") }
            TextButton(onClick = { AppState.copy(AppGraph.logs.copyText()) }) { Text("Copy all") }
        }

        if (crashText.isNotBlank()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Last crash", style = MaterialTheme.typography.titleSmall)
                    Text(crashText, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        entries.forEach { entry ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${entry.time} | ${entry.role}", style = MaterialTheme.typography.bodySmall)
                    Text("Provider: ${entry.provider} | Model: ${entry.model}",
                        style = MaterialTheme.typography.bodySmall)
                    Text("HTTP: ${entry.httpCode} | Duration: ${entry.durationMs} ms",
                        style = MaterialTheme.typography.bodySmall)
                    Text("Key ending: ${entry.keyTail}", style = MaterialTheme.typography.bodySmall)
                    Text(entry.message, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
