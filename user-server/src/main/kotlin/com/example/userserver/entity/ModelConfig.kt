package com.example.userserver.entity

import jakarta.persistence.*
import java.time.LocalDateTime

/** 模型配置 */
@Entity
@Table(name = "model_configs")
data class ModelConfig(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    /** 模型唯一标识 (如 gpt-4o, deepseek-chat) */
    @Column(unique = true, nullable = false, length = 100)
    var modelId: String = "",

    /** 模型显示名称 */
    @Column(nullable = false, length = 100)
    var modelName: String = "",

    /** API 访问地址 (如 https://api.openai.com/v1) */
    @Column(nullable = false, length = 500)
    var apiBaseUrl: String = "",

    /** API 密钥 (AES 加密存储) */
    @Column(nullable = false, length = 500)
    var apiKeyEncrypted: String = "",

    /** 温度参数 0-1 */
    @Column(nullable = false)
    var temperature: Double = 0.7,

    /** 最大 Token 限制 */
    @Column(nullable = false)
    var maxTokens: Int = 2048,

    /** 是否为默认模型 */
    @Column(nullable = false)
    var isDefault: Boolean = false,

    /** 创建时间 */
    val createdAt: LocalDateTime = LocalDateTime.now(),

    /** 更新时间 */
    var updatedAt: LocalDateTime = LocalDateTime.now(),
) {
    @PreUpdate
    fun onUpdate() { updatedAt = LocalDateTime.now() }
}
