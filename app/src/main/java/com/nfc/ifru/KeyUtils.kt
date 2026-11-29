package com.nfc.ifru

object KeyUtils {
    /** Only the last four characters are ever allowed in the Debug Log or crash file. */
    fun tail(key: String): String = if (key.length >= 4) key.takeLast(4) else "****"

    fun sanitize(text: String, keys: List<String>): String {
        var result = text
        keys.filter { it.length >= 6 }.distinct().forEach { key ->
            result = result.replace(key, "[REDACTED]")
        }
        return result
    }
}
