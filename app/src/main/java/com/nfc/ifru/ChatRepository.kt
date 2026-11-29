package com.nfc.ifru

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ChatRepository(
    private val context: Context,
    private val providers: ProviderRepository,
    private val api: ApiClient,
) {
    suspend fun send(systemPrompt: String, userText: String, modeLabel: String): String =
        withContext(Dispatchers.IO) {
            if (!NetworkMonitor.isOnline(context)) {
                return@withContext "No internet connection. Please try again."
            }

            val enabled = providers.allProfiles().filter { it.enabled }
            val primary = enabled.firstOrNull { it.id == providers.primaryId }
            val backup = enabled.firstOrNull {
                it.id == providers.backupId && it.id != primary?.id
            }
            if (primary == null && backup == null) {
                return@withContext "No enabled provider found. Add one in Settings."
            }

            var firstFailure: ApiOutcome.Failure? = null
            if (primary != null) {
                when (val result = request(primary, "Primary", systemPrompt, userText)) {
                    is ApiOutcome.Success -> {
                        saveHistory(modeLabel, userText, result.text)
                        return@withContext result.text
                    }
                    is ApiOutcome.Failure -> firstFailure = result
                }
            }

            val first = firstFailure
                ?: return@withContext "No enabled provider found. Add one in Settings."

            if (first.kind == FailureKind.AUTH) {
                return@withContext "${first.provider}: the API key looks invalid. " +
                    "Fix it in Settings. ${codeText(first.code)}."
            }

            if (first.kind !in failoverKinds || backup == null) {
                return@withContext "${first.provider} (Primary) failed. ${first.message}"
            }

            when (val second = request(backup, "Backup", systemPrompt, userText)) {
                is ApiOutcome.Success -> {
                    saveHistory(modeLabel, userText, second.text)
                    return@withContext second.text
                }
                is ApiOutcome.Failure -> {
                    return@withContext "${first.provider} (Primary, ${codeText(first.code)}) and " +
                        "${second.provider} (Backup, ${codeText(second.code)}) both failed. " +
                        "${first.message} ${second.message}"
                }
            }
        }

    suspend fun testConnection(profile: ProviderProfile): String = withContext(Dispatchers.IO) {
        if (!NetworkMonitor.isOnline(context)) {
            return@withContext "Error: No internet connection. Please try again. (HTTP 0)"
        }
        val key = providers.effectiveKey(profile)
        if (key.isBlank()) {
            return@withContext "Error: No API key set for ${profile.displayName}. " +
                "Add one in Settings. (HTTP 0)"
        }
        when (val result = api.call(
            profile = profile,
            key = key,
            systemPrompt = "You are a helpful assistant.",
            userText = "hi",
            role = "Test",
            maxTokens = AppConfig.TEST_MAX_TOKENS,
        )) {
            is ApiOutcome.Success -> "Success: HTTP ${result.code} in ${result.durationMs} ms."
            is ApiOutcome.Failure -> "Error: HTTP ${result.code}. ${result.message}"
        }
    }

    private suspend fun request(
        profile: ProviderProfile,
        role: String,
        systemPrompt: String,
        userText: String,
    ): ApiOutcome {
        val key = providers.effectiveKey(profile)
        if (key.isBlank()) {
            return ApiOutcome.Failure(
                kind = FailureKind.AUTH,
                code = 0,
                message = "No API key set for ${profile.displayName}. Add one in Settings.",
                provider = profile.displayName,
                role = role,
                durationMs = 0,
                keyTail = "****",
            )
        }
        return api.call(
            profile = profile,
            key = key,
            systemPrompt = systemPrompt,
            userText = userText,
            role = role,
            maxTokens = AppConfig.REPLY_MAX_TOKENS,
        )
    }

    private suspend fun saveHistory(mode: String, input: String, output: String) {
        if (!providers.historyEnabled) return
        try {
            HistoryDatabase.get(context).dao().insert(
                HistoryEntity(mode = mode, input = input, output = output),
            )
        } catch (e: Exception) {
            // History is best-effort; a database failure must not hide a valid answer.
        }
    }

    private fun codeText(code: Int): String = if (code == 0) "network error" else "HTTP $code"

    private companion object {
        val failoverKinds = setOf(FailureKind.RATE_LIMIT, FailureKind.SERVER, FailureKind.NETWORK)
    }
}
