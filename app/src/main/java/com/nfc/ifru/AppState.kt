package com.nfc.ifru

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class Screen { MAIN, SETTINGS, HISTORY, DEBUG_LOG }

/** Shared UI state so rotation and moving the floating window never lose input or output. */
object AppState {
    var screen by mutableStateOf(Screen.MAIN)
    var useCustomChat by mutableStateOf(false)
    var emojiMode by mutableStateOf(ChatMode.FUNNY)
    var inputText by mutableStateOf("")
    var outputText by mutableStateOf("")
    var isBusy by mutableStateOf(false)
    var toast by mutableStateOf<String?>(null)

    // Installed by the Activity or the overlay service.
    var focusInput: (() -> Unit)? = null
    var ensureFocus: (() -> Unit)? = null
    var readClipboard: (() -> String?)? = null
    var copyToClipboard: ((String) -> Unit)? = null

    fun clipboardText(): String {
        ensureFocus?.invoke()
        return readClipboard?.invoke().orEmpty()
    }

    fun copy(text: String) {
        copyToClipboard?.invoke(text)
        toast = "Copied"
    }
}
