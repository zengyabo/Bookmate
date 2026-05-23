package com.bookmate.app.data.model

data class AiMessage(
    val role: String,
    val content: String
)

data class AiChatRequest(
    val message: String,
    val history: List<AiMessage> = emptyList()
)

data class AiChatUi(
    val role: String,
    val text: String
)
