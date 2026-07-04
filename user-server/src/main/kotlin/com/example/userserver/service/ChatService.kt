package com.example.userserver.service

import com.example.userserver.dto.*
import com.example.userserver.entity.ChatMessage
import com.example.userserver.entity.ChatSession
import com.example.userserver.repository.ChatMessageRepository
import com.example.userserver.repository.ChatSessionRepository
import com.example.userserver.util.AESUtil
import com.fasterxml.jackson.databind.ObjectMapper
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.concurrent.TimeUnit

@Service
class ChatService(
    private val modelConfigService: ModelConfigService,
    private val sessionRepository: ChatSessionRepository,
    private val messageRepository: ChatMessageRepository,
    private val objectMapper: ObjectMapper,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * 发送对话请求（非流式）
     * @param userId 用户 ID
     * @param request 对话请求（OpenAI 兼容格式）
     * @return 对话响应
     */
    @Transactional
    fun chat(userId: Long, request: ChatCompletionRequest): ChatCompletionResponse {
        // 1. 从请求 model 参数或默认模型获取模型配置
        val configEntity = if (request.model != null) {
            // 按 modelId 查找
            val configs = modelConfigService.findAll()
            val match = configs.firstOrNull { it.modelId == request.model }
                ?.let { modelConfigService.findEntityById(it.id) }
                ?: modelConfigService.findDefaultEntity()
            match
        } else {
            modelConfigService.findDefaultEntity()
        }

        // 2. 创建或复用会话
        val sessionId = if (request.sessionId != null && request.sessionId > 0) {
            // 已有会话，追加消息
            request.sessionId
        } else {
            // 创建新会话
            val session = sessionRepository.save(ChatSession(
                userId = userId,
                modelConfigId = configEntity.id,
                title = request.messages.lastOrNull()?.content?.take(50) ?: "新对话",
            ))
            session.id
        }

        // 3. 保存用户消息
        val userMsg = request.messages.lastOrNull()
        if (userMsg != null) {
            messageRepository.save(ChatMessage(
                sessionId = sessionId,
                role = userMsg.role,
                content = userMsg.content,
            ))
        }

        // 4. 构建 OpenAI 请求消息列表（系统提示 + 历史 + 当前）
        val historyMessages = messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId)
        // 限制历史长度，避免超出上下文
        val recentHistory = historyMessages.takeLast(20)

        val openAiMessages = recentHistory.map { mapOf("role" to it.role, "content" to it.content) }

        // 5. 调 LLM API
        val temperature = request.temperature ?: configEntity.temperature
        val maxTokens = request.maxTokens ?: configEntity.maxTokens

        val requestBody = mapOf(
            "model" to configEntity.modelId,
            "messages" to openAiMessages,
            "temperature" to temperature,
            "max_tokens" to maxTokens,
            "stream" to false,
        )

        val jsonBody = objectMapper.writeValueAsString(requestBody)
        val apiKey = AESUtil.decrypt(configEntity.apiKeyEncrypted)
        val apiUrl = "${configEntity.apiBaseUrl}/chat/completions"

        val httpRequest = Request.Builder()
            .url(apiUrl)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toRequestBody("application/json".toMediaType()))
            .build()

        val httpResponse = client.newCall(httpRequest).execute()
        val responseBody = httpResponse.body?.string()
            ?: throw BusinessException("LLM API 返回空响应")

        if (!httpResponse.isSuccessful) {
            throw BusinessException("LLM API 错误 (${httpResponse.code}): $responseBody")
        }

        // 6. 解析响应
        val jsonResponse = objectMapper.readTree(responseBody)
        val content = jsonResponse.path("choices").path(0).path("message").path("content").asText("")
        val promptTokens = jsonResponse.path("usage").path("prompt_tokens").asInt(0)
        val completionTokens = jsonResponse.path("usage").path("completion_tokens").asInt(0)

        // 7. 保存助手消息
        messageRepository.save(ChatMessage(
            sessionId = sessionId,
            role = "assistant",
            content = content,
            promptTokens = promptTokens,
            completionTokens = completionTokens,
        ))

        // 更新会话时间
        sessionRepository.findById(sessionId).ifPresent { session ->
            session.updatedAt = java.time.LocalDateTime.now()
            sessionRepository.save(session)
        }

        return ChatCompletionResponse(
            model = configEntity.modelId,
            choices = listOf(Choice(
                message = ChatMessageDto(role = "assistant", content = content),
            )),
            usage = Usage(promptTokens, completionTokens, promptTokens + completionTokens),
        )
    }

    /** 测试模型对话（不保存历史） */
    fun testChat(request: ChatTestRequest): String {
        val configEntity = modelConfigService.findEntityById(request.configId)

        val messages = listOf(
            mapOf("role" to "user", "content" to request.message),
        )

        val temperature = request.temperature ?: configEntity.temperature
        val maxTokens = request.maxTokens ?: configEntity.maxTokens

        val requestBody = mapOf(
            "model" to configEntity.modelId,
            "messages" to messages,
            "temperature" to temperature,
            "max_tokens" to maxTokens,
            "stream" to false,
        )

        val jsonBody = objectMapper.writeValueAsString(requestBody)
        val apiKey = AESUtil.decrypt(configEntity.apiKeyEncrypted)
        val apiUrl = "${configEntity.apiBaseUrl}/chat/completions"

        val httpRequest = Request.Builder()
            .url(apiUrl)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toRequestBody("application/json".toMediaType()))
            .build()

        val httpResponse = client.newCall(httpRequest).execute()
        val responseBody = httpResponse.body?.string()
            ?: throw BusinessException("LLM API 返回空响应")

        if (!httpResponse.isSuccessful) {
            throw BusinessException("LLM API 错误 (${httpResponse.code}): $responseBody")
        }

        val jsonResponse = objectMapper.readTree(responseBody)
        return jsonResponse.path("choices").path(0).path("message").path("content").asText("(无响应)")
    }

    /** 获取会话历史 */
    fun getSessionMessages(sessionId: Long): List<ChatMessage> {
        return messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId)
    }

    /** 获取用户的会话列表 */
    fun getUserSessions(userId: Long, page: Int = 0, size: Int = 20) =
        sessionRepository.findByUserIdOrderByUpdatedAtDesc(userId, org.springframework.data.domain.PageRequest.of(page, size))

    /** 构建意图识别用的 System Prompt */
    fun buildIntentSystemPrompt(): String = """你是一个智能家居控制助手。请解析用户意图，只返回 JSON 格式，不要包含其他文字。

支持的 intent 类型：
1. "control" — 设备控制（如开关灯、调温度等）
2. "query_weather" — 查询天气
3. "chat" — 普通对话

返回格式：
{"intent":"控制类型","device":"设备名","action":"操作","params":{}}

示例：
- "打开客厅灯" → {"intent":"control","device":"light","action":"turnOn","params":{"location":"客厅"}}
- "把空调调到26度" → {"intent":"control","device":"air_conditioner","action":"setTemperature","params":{"temperature":26}}
- "北京天气怎么样" → {"intent":"query_weather","device":null,"action":null,"params":{"location":"北京"}}
- "你好" → {"intent":"chat","device":null,"action":null,"params":{}}
""".trimIndent()
}
