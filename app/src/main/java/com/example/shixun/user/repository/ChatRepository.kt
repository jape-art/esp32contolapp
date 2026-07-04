package com.example.shixun.user.repository

import com.example.shixun.user.api.UserApi
import com.example.shixun.user.model.*

/**
 * AI 对话仓库，封装对 user-server 的 chat API 调用
 * （需要用户登录状态）
 */
object ChatRepository {

    private val api: UserApi? get() = try {
        RetrofitClient.api
    } catch (_: Exception) { null }

    /** 对话 */
    suspend fun chat(
        message: String,
        history: List<Pair<String, String>> = emptyList(),
        model: String? = null,
    ): Result<String> {
        val a = api ?: return Result.failure(Exception("服务未连接，请先登录"))
        return try {
            val messages = mutableListOf<ChatMessageDto>()
            // 系统提示
            messages.add(ChatMessageDto("system",
                "你是一个友好的智能家居助手。回复简洁自然，长度控制在30-100字。"))
            // 历史消息
            for ((role, content) in history.takeLast(6)) {
                messages.add(ChatMessageDto(role, content))
            }
            // 当前消息
            messages.add(ChatMessageDto("user", message))

            val response = a.chat(ChatCompletionRequest(
                model = model,
                messages = messages,
            ))
            val body = response.body()
            if (response.isSuccessful && body?.data != null) {
                Result.success(body.data.replyText)
            } else {
                val msg = body?.message ?: "对话请求失败 (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("网络错误: ${e.message}"))
        }
    }

    /** 意图识别 */
    suspend fun recognize(text: String): Result<IntentResult> {
        val a = api ?: return Result.failure(Exception("服务未连接"))
        return try {
            val response = a.recognize(mapOf("text" to text))
            val body = response.body()
            if (response.isSuccessful && body?.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "识别失败"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("网络错误: ${e.message}"))
        }
    }
}
