package com.nfc.ifru

/**
 * Central configuration.
 *
 * No API key is stored here. Keys and models are edited in the in-app Settings screen.
 * The two build-time fallback keys come from optional GitHub Actions secrets.
 */
object AppConfig {
    const val CHAT_COMPLETIONS_PATH = "/chat/completions"
    const val TIMEOUT_SECONDS = 30L
    const val MAX_LOG_ENTRIES = 200
    const val TEST_MAX_TOKENS = 16
    const val REPLY_MAX_TOKENS = 220

    // Groq official docs: https://console.groq.com/docs/openai (base URL)
    // and https://console.groq.com/docs/models (model IDs).
    const val GROQ_BASE_URL = "https://api.groq.com/openai/v1"
    const val GROQ_MODEL = "openai/gpt-oss-20b"

    // Gemini official docs: https://ai.google.dev/gemini-api/docs/openai (base URL)
    // and https://ai.google.dev/gemini-api/docs/models (Gemini 3.5 Flash-Lite).
    const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/openai/"
    // TODO: Free-tier availability depends on the Google AI Studio project. Edit this model
    // in Settings if Google changes the free Flash-Lite model.
    const val GEMINI_MODEL = "gemini-3.5-flash-lite"
}
