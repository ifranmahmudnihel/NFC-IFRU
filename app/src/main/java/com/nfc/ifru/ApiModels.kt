package com.nfc.ifru

import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(val role: String, val content: String)

@Serializable
data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val max_tokens: Int? = null,
)

@Serializable
data class ChatChoice(val message: ChatMessage = ChatMessage(role = "assistant", content = ""))

@Serializable
data class ChatResponse(val choices: List<ChatChoice> = emptyList())
