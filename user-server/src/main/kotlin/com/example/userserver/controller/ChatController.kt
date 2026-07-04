package com.example.userserver.controller

import com.example.userserver.dto.*
import com.example.userserver.service.ChatService
import com.example.userserver.service.IntentRecognitionService
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/chat")
class ChatController(
    private val chatService: ChatService,
    private val intentService: IntentRecognitionService,
) {
    /** 对话接口 (OpenAI 兼容) */
    @PostMapping("/completions")
    fun chat(
        @AuthenticationPrincipal user: UserDetails,
        @RequestBody request: ChatCompletionRequest,
    ): ResponseEntity<ApiResponse<ChatCompletionResponse>> {
        val userId = (user as? com.example.userserver.security.UserPrincipal)?.userId ?: 0L
        val response = chatService.chat(userId, request)
        return ResponseEntity.ok(ApiResponse.success(response))
    }

    /** 测试模型（不保存历史） */
    @PostMapping("/test")
    fun testChat(@RequestBody request: ChatTestRequest): ResponseEntity<ApiResponse<String>> {
        val response = chatService.testChat(request)
        return ResponseEntity.ok(ApiResponse.success(response))
    }

    /** 获取会话历史 */
    @GetMapping("/sessions/{sessionId}/messages")
    fun getMessages(@PathVariable sessionId: Long): ResponseEntity<ApiResponse<List<ChatMessageDto>>> {
        val messages = chatService.getSessionMessages(sessionId)
        val dtos = messages.map { ChatMessageDto(role = it.role, content = it.content) }
        return ResponseEntity.ok(ApiResponse.success(dtos))
    }

    /** 获取用户会话列表 */
    @GetMapping("/sessions")
    fun getSessions(
        @AuthenticationPrincipal user: UserDetails,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<ApiResponse<Any>> {
        val userId = (user as? com.example.userserver.security.UserPrincipal)?.userId ?: 0L
        val sessions = chatService.getUserSessions(userId, page, size)
        return ResponseEntity.ok(ApiResponse.success(sessions))
    }

    /** 意图识别 */
    @PostMapping("/recognize")
    fun recognize(@RequestBody body: Map<String, String>): ResponseEntity<ApiResponse<IntentResult>> {
        val input = body["text"] ?: throw IllegalArgumentException("text 不能为空")
        val result = intentService.recognize(input)
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}
