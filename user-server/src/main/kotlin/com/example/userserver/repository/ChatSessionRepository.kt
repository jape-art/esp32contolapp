package com.example.userserver.repository

import com.example.userserver.entity.ChatSession
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository

interface ChatSessionRepository : JpaRepository<ChatSession, Long> {
    fun findByUserIdOrderByUpdatedAtDesc(userId: Long, pageable: Pageable): Page<ChatSession>
    fun findByUserIdAndModelConfigIdOrderByUpdatedAtDesc(userId: Long, modelConfigId: Long, pageable: Pageable): Page<ChatSession>
}
