package com.nfc.ifru

import android.content.Context
import android.util.Log
import kotlin.system.exitProcess

class CrashHandler(
    context: Context,
    private val previous: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {
    private val app = context.applicationContext

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        val keys = try {
            AppGraph.providers.knownKeys()
        } catch (e: Exception) {
            emptyList()
        }
        val body = KeyUtils.sanitize(Log.getStackTraceString(throwable), keys)
        try {
            AppGraph.logs.writeCrash(body)
            AppGraph.logs.add(
                LogEntry(
                    time = AppGraph.logs.stamp(),
                    provider = "Crash",
                    model = "-",
                    httpCode = 0,
                    role = "Crash",
                    durationMs = 0,
                    message = body.lineSequence().firstOrNull { it.isNotBlank() } ?: "Crash",
                    keyTail = "****",
                ),
            )
        } catch (e: Exception) {
            // Best effort: never mask the original crash.
        }
        previous?.uncaughtException(thread, throwable) ?: exitProcess(1)
    }
}
