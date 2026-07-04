package com.example.userserver.repository

import com.example.userserver.entity.ChatMessage
import org.springframework.data.jpa.repository.JpaRepository

interface ChatMessageRepository : JpaRepository<ChatMessage, Long> {
    fun findBySessionIdOrderByCreatedAtAsc(sessionId: Long): List<ChatMessage>
    fun deleteBySessionId(sessionId: Long)
}
