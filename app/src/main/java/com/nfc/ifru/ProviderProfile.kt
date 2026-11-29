package com.nfc.ifru

import kotlinx.serialization.Serializable

/** One OpenAI-compatible provider. Only these values differ between providers. */
@Serializable
data class ProviderProfile(
    val id: String,
    val displayName: String,
    val baseUrl: String,
    val modelName: String,
    val apiKey: String = "",
    val enabled: Boolean = true,
)
