package com.example.userserver.service

import com.example.userserver.entity.AuditLog
import com.example.userserver.repository.AuditLogRepository
import jakarta.servlet.http.HttpServletRequest
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service

@Service
class AuditService(
    private val auditLogRepository: AuditLogRepository,
) {
    /** 记录操作日志 */
    fun log(
        operator: String,
        operatorId: Long,
        action: String,
        targetType: String,
        targetId: Long?,
        detail: String,
        ipAddress: String = "",
    ) {
        val log = AuditLog(
            operator = operator,
            operatorId = operatorId,
            action = action,
            targetType = targetType,
            targetId = targetId,
            detail = detail,
            ipAddress = ipAddress,
        )
        auditLogRepository.save(log)
    }

    /** 获取审计日志（分页） */
    fun getLogs(page: Int = 0, size: Int = 20): Page<AuditLog> {
        return auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size))
    }

    /** 从请求中提取 IP */
    fun resolveIp(request: HttpServletRequest): String {
        var ip = request.getHeader("X-Forwarded-For")
        if (ip.isNullOrBlank()) {
            ip = request.getHeader("X-Real-IP")
        }
        if (ip.isNullOrBlank()) {
            ip = request.remoteAddr
        }
        return ip ?: "unknown"
    }
}
