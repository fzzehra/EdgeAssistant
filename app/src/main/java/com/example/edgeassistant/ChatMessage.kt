package com.example.edgeassistant

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val durationMs: Long? = null,
    val isError: Boolean = false,
    val attachedImageCount: Int = 0
)