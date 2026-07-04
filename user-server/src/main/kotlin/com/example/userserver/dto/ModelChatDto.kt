package com.example.userserver.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank

/** 模型配置请求 */
data class ModelConfigRequest(
    @field:NotBlank(message = "模型ID不能为空")
    val modelId: String,

    @field:NotBlank(message = "模型名称不能为空")
    val modelName: String,

    @field:NotBlank(message = "API地址不能为空")
    val apiBaseUrl: String,

    @field:NotBlank(message = "API密钥不能为空")
    val apiKey: String,

    @field:Min(0) @field:Max(1)
    val temperature: Double = 0.7,

    @field:Min(1)
    val maxTokens: Int = 2048,

    val isDefault: Boolean = false,
)

/** 模型配置响应 */
data class ModelConfigResponse(
    val id: Long,
    val modelId: String,
    val modelName: String,
    val apiBaseUrl: String,
    val temperature: Double,
    val maxTokens: Int,
    val isDefault: Boolean,
    val createdAt: String,
)

/** 对话请求 (OpenAI 兼容) */
data class ChatCompletionRequest(
    val model: String? = null,
    val messages: List<ChatMessageDto> = emptyList(),
    val temperature: Double? = null,
    val maxTokens: Int? = null,
    val stream: Boolean = false,
    val sessionId: Long? = null,
)

data class ChatMessageDto(
    val role: String,  // system / user / assistant
    val content: String,
)

/** 对话响应 (OpenAI 兼容) */
data class ChatCompletionResponse(
    val id: String = "chatcmpl-" + java.util.UUID.randomUUID().toString().take(8),
    val `object`: String = "chat.completion",
    val created: Long = System.currentTimeMillis() / 1000,
    val model: String = "",
    val choices: List<Choice> = emptyList(),
    val usage: Usage? = null,
)

data class Choice(
    val index: Int = 0,
    val message: ChatMessageDto,
    val finishReason: String? = "stop",
)

data class Usage(
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val totalTokens: Int = 0,
)

/** 测试对话请求 */
data class ChatTestRequest(
    val configId: Long,
    val message: String,
    val temperature: Double? = null,
    val maxTokens: Int? = null,
)

/** 意图识别结果 */
data class IntentResult(
    val intent: String = "chat",          // control / query_weather / chat
    val device: String? = null,           // 设备名
    val action: String? = null,           // 操作
    val params: Map<String, Any> = emptyMap(), // 参数
    val commandText: String? = null,      // MQTT 命令文本
)
