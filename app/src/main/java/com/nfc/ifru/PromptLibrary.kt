package com.nfc.ifru

/** Each prompt is stored separately so modes never mix. */
object PromptLibrary {
    const val SEARCH_PROMPT =
        "You are a helpful information assistant. Give a simple, clear and neutral answer " +
            "to the user's question in English. You have no live internet access and cannot " +
            "provide today's prices or news."

    const val FUNNY_PROMPT =
        "You are a funny person. Understand the user's message and write a reply in English " +
            "in a humorous, light and witty way."

    const val NORMAL_PROMPT =
        "Understand the user's message and write a reply in English in a natural, polite " +
            "and straightforward way."

    const val CASUAL_PROMPT =
        "You are the user's close friend. Understand the message and write a reply in English " +
            "in a relaxed, informal and easygoing way."

    const val ANGRY_PROMPT =
        "Understand the message and write a reply in English in a harsh, fiery and angry tone, " +
            "but never use profanity or offensive words."

    const val MENTALIST_PROMPT =
        "Analyze the message deeply. Sense the sender's hidden thoughts, true intent and " +
            "emotions, and write a sharp, insightful reply in English based on that."

    fun promptFor(mode: ChatMode): String = when (mode) {
        ChatMode.SEARCH -> SEARCH_PROMPT
        ChatMode.FUNNY -> FUNNY_PROMPT
        ChatMode.NORMAL -> NORMAL_PROMPT
        ChatMode.CASUAL -> CASUAL_PROMPT
        ChatMode.ANGRY -> ANGRY_PROMPT
        ChatMode.MENTALIST -> MENTALIST_PROMPT
    }
}

enum class ChatMode(val label: String, val emoji: String) {
    SEARCH("Search", "🔍"),
    FUNNY("Funny", "😂"),
    NORMAL("Normal", "🙂"),
    CASUAL("Casual", "😎"),
    ANGRY("Angry", "😡"),
    MENTALIST("Mentalist", "🧠"),
}
