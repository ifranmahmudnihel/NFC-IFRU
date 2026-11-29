package com.nfc.ifru

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

enum class FailureKind { RATE_LIMIT, SERVER, NETWORK, AUTH, OTHER, EMPTY }

sealed class ApiOutcome {
    data class Success(
        val text: String,
        val code: Int = 200,
        val durationMs: Long = 0,
    ) : ApiOutcome()
    data class Failure(
        val kind: FailureKind,
        val code: Int,
        val message: String,
        val provider: String,
        val role: String,
        val durationMs: Long,
        val keyTail: String,
    ) : ApiOutcome()
}

class ApiClient(private val logRepository: LogRepository) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(AppConfig.TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(AppConfig.TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(AppConfig.TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(AppConfig.TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    suspend fun call(
        profile: ProviderProfile,
        key: String,
        systemPrompt: String,
        userText: String,
        role: String,
        maxTokens: Int? = null,
    ): ApiOutcome = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        var code = 0
        try {
            val url = profile.baseUrl.trimEnd('/') + AppConfig.CHAT_COMPLETIONS_PATH
            val body = json.encodeToString(
                ChatRequest(
                    model = profile.modelName,
                    messages = listOf(
                        ChatMessage(role = "system", content = systemPrompt),
                        ChatMessage(role = "user", content = userText),
                    ),
                    max_tokens = maxTokens,
                ),
            )
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $key")
                .header("Content-Type", "application/json")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                code = response.code
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val kind = kindFor(code)
                    return@withContext failure(kind, code, messageFor(code), profile, role, started, key)
                }

                val parsed = json.decodeFromString<ChatResponse>(raw)
                val answer = (parsed.choices.firstOrNull()?.message?.content.orEmpty()).clean()
                if (answer.isBlank()) {
                    return@withContext failure(
                        FailureKind.EMPTY,
                        code,
                        "The model gave no answer. Please try again.",
                        profile,
                        role,
                        started,
                        key,
                    )
                }

                logRepository.add(
                    LogEntry(
                        time = logRepository.stamp(),
                        provider = profile.displayName,
                        model = profile.modelName,
                        httpCode = code,
                        role = role,
                        durationMs = System.currentTimeMillis() - started,
                        message = "Success",
                        keyTail = KeyUtils.tail(key),
                    ),
                )
                ApiOutcome.Success(
                    text = answer,
                    code = code,
                    durationMs = System.currentTimeMillis() - started,
                )
            }
        } catch (e: SocketTimeoutException) {
            failure(
                FailureKind.NETWORK,
                0,
                "The request timed out. Please try again.",
                profile,
                role,
                started,
                key,
            )
        } catch (e: IOException) {
            failure(
                FailureKind.NETWORK,
                0,
                "No internet connection. Please try again.",
                profile,
                role,
                started,
                key,
            )
        } catch (e: Exception) {
            failure(
                FailureKind.OTHER,
                code,
                "Request failed: ${e.javaClass.simpleName}",
                profile,
                role,
                started,
                key,
            )
        }
    }

    private fun failure(
        kind: FailureKind,
        code: Int,
        message: String,
        profile: ProviderProfile,
        role: String,
        started: Long,
        key: String,
    ): ApiOutcome.Failure {
        val duration = System.currentTimeMillis() - started
        logRepository.add(
            LogEntry(
                time = logRepository.stamp(),
                provider = profile.displayName,
                model = profile.modelName,
                httpCode = code,
                role = role,
                durationMs = duration,
                message = message,
                keyTail = KeyUtils.tail(key),
            ),
        )
        return ApiOutcome.Failure(
            kind = kind,
            code = code,
            message = message,
            provider = profile.displayName,
            role = role,
            durationMs = duration,
            keyTail = KeyUtils.tail(key),
        )
    }

    private fun kindFor(code: Int): FailureKind = when (code) {
        429 -> FailureKind.RATE_LIMIT
        401, 403 -> FailureKind.AUTH
        in 500..599 -> FailureKind.SERVER
        else -> FailureKind.OTHER
    }

    private fun messageFor(code: Int): String = when (code) {
        429 -> "Too many requests. Please wait a moment and try again."
        401 -> "Invalid API key."
        403 -> "Access forbidden. The API key may not have permission."
        in 500..599 -> "Server error (HTTP $code)."
        else -> "Request failed with HTTP $code."
    }

    private fun String.clean(): String = this
        .replace(Regex("<think>.*?</think>", RegexOption.DOT_MATCHES_ALL), "")
        .replace(Regex("<thinking>.*?</thinking>", RegexOption.DOT_MATCHES_ALL), "")
        .replace(Regex("<reasoning>.*?</reasoning>", RegexOption.DOT_MATCHES_ALL), "")
        .replace(Regex("^<think>.*", RegexOption.DOT_MATCHES_ALL), "")
        .replace(Regex("</?(think|thinking|reasoning)>"), "")
        .trim()
}
