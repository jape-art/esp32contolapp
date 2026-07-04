package com.example.userserver.repository

import com.example.userserver.entity.AuditLog
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface AuditLogRepository : JpaRepository<AuditLog, Long> {
    fun findAllByOrderByCreatedAtDesc(pageable: Pageable): Page<AuditLog>
    fun findByOperatorOrderByCreatedAtDesc(operator: String, pageable: Pageable): Page<AuditLog>
}
