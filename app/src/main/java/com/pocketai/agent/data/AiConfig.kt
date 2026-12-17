package com.pocketai.agent.data

data class AiConfig(
    val baseUrl: String = "https://api.openai.com/v1",
    val apiKey: String = "",
    val model: String = "gpt-4.1-mini"
) {
    fun isReady(): Boolean = baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank()
}

data class AiMessage(
    val role: String,
    val content: String
)

data class ChatLine(
    val isUser: Boolean,
    val content: String
)