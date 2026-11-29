package com.nfc.ifru

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NfcIfruRoot(onClose: () -> Unit, onMinimize: () -> Unit) {
    NfcIfruTheme {
        Surface(
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
            color = Color(0xCC080C14),
            shape = RoundedCornerShape(16.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (AppState.screen) {
                    Screen.MAIN -> MainContent(onClose, onMinimize)
                    Screen.SETTINGS -> SettingsScreen(onBack = { AppState.screen = Screen.MAIN })
                    Screen.HISTORY -> HistoryScreen(onBack = { AppState.screen = Screen.MAIN })
                    Screen.DEBUG_LOG -> DebugLogScreen(onBack = { AppState.screen = Screen.MAIN })
                }
                val toast = AppState.toast
                LaunchedEffect(toast) {
                    if (toast != null) {
                        delay(1500)
                        AppState.toast = null
                    }
                }
                if (toast != null) {
                    Text(
                        text = toast,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MainContent(onClose: () -> Unit, onMinimize: () -> Unit) {
    val scope = rememberCoroutineScope()
    val effectiveMode = if (AppState.useCustomChat) AppState.emojiMode else ChatMode.SEARCH

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("NFC.IFRU", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary)
            Row {
                IconButton(onClick = { AppState.screen = Screen.SETTINGS }) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings")
                }
                TextButton(onClick = onMinimize) { Text("Minimize") }
                TextButton(onClick = onClose) { Text("Close window") }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !AppState.useCustomChat,
                onClick = { AppState.useCustomChat = false },
                label = { Text("Search") },
            )
            FilterChip(
                selected = AppState.useCustomChat,
                onClick = { AppState.useCustomChat = true },
                label = { Text("Custom Chat") },
            )
        }

        if (AppState.useCustomChat) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Reply style",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(ChatMode.FUNNY, ChatMode.NORMAL, ChatMode.CASUAL)
                        .forEach { ModeChip(it) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(ChatMode.ANGRY, ChatMode.MENTALIST)
                        .forEach { ModeChip(it) }
                }
            }
        }

        OutlinedTextField(
            value = AppState.inputText,
            onValueChange = { AppState.inputText = it },
            label = { Text(if (AppState.useCustomChat) "Message or pasted text" else "Question") },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 80.dp)
                .onFocusChanged { if (it.isFocused) AppState.focusInput?.invoke() },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (AppState.isBusy) return@Button
                    scope.launch {
                        AppState.isBusy = true
                        AppState.outputText = try {
                            AppGraph.chat.send(
                                systemPrompt = PromptLibrary.promptFor(effectiveMode),
                                userText = AppState.inputText,
                                modeLabel = effectiveMode.label,
                            )
                        } catch (e: Exception) {
                            "Error: ${e.javaClass.simpleName}"
                        }
                        AppState.isBusy = false
                    }
                },
                enabled = !AppState.isBusy,
            ) { Text(if (AppState.isBusy) "Sending..." else "Submit") }

            TextButton(onClick = { AppState.inputText = AppState.clipboardText() }) {
                Text("Paste")
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
        ) {
            if (AppState.isBusy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Text("  Thinking...", modifier = Modifier.padding(start = 8.dp))
                }
            } else {
                Text(AppState.outputText)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { AppState.copy(AppState.outputText) }) { Text("Copy output") }
            TextButton(onClick = { AppState.screen = Screen.HISTORY }) { Text("History") }
            TextButton(onClick = { AppState.screen = Screen.DEBUG_LOG }) { Text("Debug Log") }
        }
    }
}

@Composable
private fun ModeChip(mode: ChatMode) {
    FilterChip(
        selected = AppState.emojiMode == mode,
        onClick = { AppState.emojiMode = mode },
        label = { Text("${mode.emoji} ${mode.label}") },
    )
}
