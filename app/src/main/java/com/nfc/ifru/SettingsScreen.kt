package com.nfc.ifru

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val repo = AppGraph.providers
    val scope = rememberCoroutineScope()
    var profiles by remember { mutableStateOf(repo.allProfiles()) }
    var primaryId by remember { mutableStateOf(repo.primaryId) }
    var backupId by remember { mutableStateOf(repo.backupId) }
    var historyEnabled by remember { mutableStateOf(repo.historyEnabled) }
    var editor by remember { mutableStateOf<ProviderProfile?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var testMessage by remember { mutableStateOf("") }
    var testingId by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        profiles = repo.allProfiles()
        primaryId = repo.primaryId
        backupId = repo.backupId
    }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Settings", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary)
            TextButton(onClick = onBack) { Text("Back") }
        }

        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Switch(
                checked = historyEnabled,
                onCheckedChange = {
                    repo.historyEnabled = it
                    historyEnabled = it
                },
            )
            Text("Save history", modifier = Modifier.padding(start = 8.dp))
        }

        profiles.forEach { profile ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(profile.displayName, style = MaterialTheme.typography.titleMedium)
                    Text("Model: ${profile.modelName}", style = MaterialTheme.typography.bodySmall)
                    Text("Base URL: ${profile.baseUrl}", style = MaterialTheme.typography.bodySmall)

                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Switch(
                            checked = profile.enabled,
                            onCheckedChange = {
                                repo.setEnabled(profile.id, it)
                                refresh()
                            },
                        )
                        Text("Enabled", modifier = Modifier.padding(start = 8.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = primaryId == profile.id,
                            onClick = { repo.primaryId = profile.id; refresh() },
                            label = { Text("Primary") },
                        )
                        FilterChip(
                            selected = backupId == profile.id,
                            onClick = { repo.backupId = profile.id; refresh() },
                            label = { Text("Backup") },
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            editor = profile
                            showEditor = true
                        }) { Text("Edit") }
                        TextButton(onClick = {
                            repo.delete(profile.id)
                            refresh()
                        }) { Text("Delete") }
                        TextButton(
                            onClick = {
                                if (testingId != null) return@TextButton
                                testingId = profile.id
                                testMessage = "Testing ${profile.displayName}..."
                                scope.launch {
                                    testMessage = try {
                                        AppGraph.chat.testConnection(profile)
                                    } catch (e: Exception) {
                                        "Error: ${e.javaClass.simpleName}"
                                    }
                                    testingId = null
                                }
                            },
                            enabled = testingId == null,
                        ) { Text("Test connection") }
                    }
                }
            }
        }

        Button(onClick = {
            editor = ProviderProfile(
                id = UUID.randomUUID().toString(),
                displayName = "Custom provider",
                baseUrl = "",
                modelName = "",
            )
            showEditor = true
        }) { Text("Add profile") }

        if (testMessage.isNotBlank()) {
            Text(testMessage, style = MaterialTheme.typography.bodySmall)
        }
    }

    if (showEditor && editor != null) {
        ProfileEditor(
            initial = editor!!,
            onSave = { updated ->
                repo.upsert(updated)
                refresh()
                showEditor = false
                editor = null
            },
            onCancel = {
                showEditor = false
                editor = null
            },
        )
    }
}

@Composable
private fun ProfileEditor(
    initial: ProviderProfile,
    onSave: (ProviderProfile) -> Unit,
    onCancel: () -> Unit,
) {
    var name by remember { mutableStateOf(initial.displayName) }
    var baseUrl by remember { mutableStateOf(initial.baseUrl) }
    var model by remember { mutableStateOf(initial.modelName) }
    var key by remember { mutableStateOf(initial.apiKey) }
    var showKey by remember { mutableStateOf(false) }

    // Rendered inline instead of AlertDialog: a Service overlay has no Activity
    // window token, so Compose Dialog would crash on this floating window.
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (initial.displayName == "Custom provider") "Add profile" else "Edit profile",
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
            OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") })
            OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model name") })
            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("API key") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Show or hide API key",
                        )
                    }
                },
            )
            TextButton(onClick = { key = AppState.clipboardText() }) { Text("Paste key from clipboard") }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onCancel) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(
                            initial.copy(
                                displayName = name.trim(),
                                baseUrl = baseUrl.trim(),
                                modelName = model.trim(),
                                apiKey = key.trim(),
                            ),
                        )
                    },
                    enabled = name.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank(),
                ) { Text("Save") }
            }
        }
    }
}
