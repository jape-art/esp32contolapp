package com.example.userserver.entity

import jakarta.persistence.*
import java.time.LocalDateTime

/** 对话会话 */
@Entity
@Table(name = "chat_sessions")
data class ChatSession(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    /** 会话标题（根据首条消息自动生成） */
    @Column(length = 200)
    var title: String = "新对话",

    /** 关联用户 ID */
    @Column(nullable = false)
    var userId: Long = 0,

    /** 关联模型配置 ID */
    @Column(nullable = false)
    var modelConfigId: Long = 0,

    val createdAt: LocalDateTime = LocalDateTime.now(),
    var updatedAt: LocalDateTime = LocalDateTime.now(),
) {
    @PreUpdate
    fun onUpdate() { updatedAt = LocalDateTime.now() }
}

/** 对话消息 */
@Entity
@Table(name = "chat_messages")
data class ChatMessage(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    /** 所属会话 ID */
    @Column(nullable = false)
    var sessionId: Long = 0,

    /** 角色: system / user / assistant */
    @Column(nullable = false, length = 20)
    var role: String = "",

    /** 消息内容 */
    @Column(columnDefinition = "TEXT", nullable = false)
    var content: String = "",

    /** 输入 token 数 */
    var promptTokens: Int = 0,

    /** 输出 token 数 */
    var completionTokens: Int = 0,

    val createdAt: LocalDateTime = LocalDateTime.now(),
)
