package com.example.shixun.model

/**
 * 单条 AI 对话消息。
 */
data class AiChatMessage(
    val role: Role,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
) {
    enum class Role { USER, AI, SYSTEM }
}
