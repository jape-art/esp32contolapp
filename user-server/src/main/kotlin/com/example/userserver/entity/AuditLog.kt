package com.example.userserver.entity

import jakarta.persistence.*
import java.time.LocalDateTime

/**
 * 操作审计日志。
 * 记录所有用户数据变更操作：操作人、操作时间、操作内容、IP地址。
 */
@Entity
@Table(name = "audit_logs")
data class AuditLog(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    /** 操作人用户名 */
    @Column(nullable = false, length = 50)
    var operator: String = "",

    /** 操作人 ID */
    var operatorId: Long = 0,

    /** 操作类型: CREATE / UPDATE / DELETE / LOGIN / LOGOUT */
    @Column(nullable = false, length = 20)
    var action: String = "",

    /** 操作目标类型: USER / SYSTEM */
    @Column(length = 20)
    var targetType: String = "",

    /** 操作目标 ID */
    var targetId: Long? = null,

    /** 操作详情 */
    @Column(length = 1000)
    var detail: String = "",

    /** 操作人 IP */
    @Column(length = 50)
    var ipAddress: String = "",

    /** 操作时间 */
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
