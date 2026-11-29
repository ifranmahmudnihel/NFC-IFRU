package com.nfc.ifru

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun NfcIfruTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = Color(0xFF0A84FF),
        onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF66B2FF),
        background = Color(0xFF080C14),
        surface = Color(0xFF111827),
        surfaceVariant = Color(0xFF1B2536),
        error = Color(0xFFFF6B6B),
    )
    MaterialTheme(colorScheme = colors, content = content)
}
