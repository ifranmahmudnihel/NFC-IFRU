package com.nfc.ifru

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

@Serializable
data class LogEntry(
    val time: String,
    val provider: String,
    val model: String,
    val httpCode: Int,
    val role: String,
    val durationMs: Long,
    val message: String,
    val keyTail: String,
)

class LogRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("nfc_ifru_logs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun all(): List<LogEntry> {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        return try {
            json.decodeFromString<List<LogEntry>>(raw)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun add(entry: LogEntry) {
        val list = all().toMutableList()
        list.add(0, entry)
        while (list.size > AppConfig.MAX_LOG_ENTRIES) {
            list.removeAt(list.lastIndex)
        }
        prefs.edit().putString(KEY_ENTRIES, json.encodeToString(list)).apply()
    }

    fun copyText(): String = all().joinToString(separator = "\n\n") { entry ->
        listOf(
            "Time: ${entry.time}",
            "Provider: ${entry.provider}",
            "Model: ${entry.model}",
            "Role: ${entry.role}",
            "HTTP: ${entry.httpCode}",
            "Duration: ${entry.durationMs} ms",
            "Key ending: ${entry.keyTail}",
            "Result: ${entry.message}",
        ).joinToString("\n")
    }

    fun crashText(): String {
        val file = File(appContext.filesDir, CRASH_FILE)
        return if (file.exists()) file.readText() else ""
    }

    fun writeCrash(text: String) {
        File(appContext.filesDir, CRASH_FILE).writeText(text)
    }

    fun clearCrash() {
        File(appContext.filesDir, CRASH_FILE).delete()
    }

    fun stamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        .format(java.util.Date())

    private companion object {
        const val KEY_ENTRIES = "entries"
        const val CRASH_FILE = "crash_log.txt"
    }
}
