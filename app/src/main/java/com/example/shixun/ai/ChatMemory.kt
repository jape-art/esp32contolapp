package com.example.shixun.ai

import com.example.shixun.model.AiChatMessage

/**
 * 对话记忆管理器。
 * 滑动窗口保留最近 [maxHistorySize] 条消息，支持上下文构建。
 */
class ChatMemory(private val maxHistorySize: Int = 20) {

    private val history = ArrayDeque<AiChatMessage>(maxHistorySize)

    fun add(message: AiChatMessage) {
        history.addLast(message)
        if (history.size > maxHistorySize) {
            history.removeFirst()
        }
    }

    /** 用于构建 Prompt 的聊天上下文（最近 N 条） */
    fun buildContext(maxMessages: Int = 10): String {
        if (history.isEmpty()) return "（无历史对话）"
        return history.takeLast(maxMessages.coerceAtMost(history.size))
            .joinToString("\n") { msg ->
                when (msg.role) {
                    AiChatMessage.Role.USER -> "用户：${msg.content}"
                    AiChatMessage.Role.AI -> "助手：${msg.content.take(200)}"
                    else -> ""
                }
            }
    }

    fun clear() { history.clear() }
    val size: Int get() = history.size
    val isEmpty: Boolean get() = history.isEmpty()
    fun allMessages(): List<AiChatMessage> = history.toList()
}
