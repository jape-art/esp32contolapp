package com.example.shixun.user.model

/** 对话消息 DTO */
data class ChatMessageDto(
    val role: String,  // system / user / assistant
    val content: String,
)

/** 对话请求 */
data class ChatCompletionRequest(
    val model: String? = null,
    val messages: List<ChatMessageDto> = emptyList(),
    val temperature: Double? = null,
    val maxTokens: Int? = null,
    val stream: Boolean = false,
    val sessionId: Long? = null,
)

/** 对话响应 */
data class ChatCompletionResponse(
    val id: String = "",
    val `object`: String = "chat.completion",
    val created: Long = 0,
    val model: String = "",
    val choices: List<Choice> = emptyList(),
    val usage: Usage? = null,
) {
    val replyText: String get() = choices.firstOrNull()?.message?.content ?: ""
}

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

/** 意图识别结果 */
data class IntentResult(
    val intent: String = "chat",           // control / query_weather / chat
    val device: String? = null,
    val action: String? = null,
    val params: Map<String, Any> = emptyMap(),
    val commandText: String? = null,
) {
    /** MQTT 命令字符串 */
    val mqttCommand: String? get() {
        if (intent != "control" || device == null || action == null) return null
        val location = params["location"] ?: ""
        return if (location.toString().isNotEmpty()) "${action}:${device}:${location}" else "${action}:${device}"
    }
}
