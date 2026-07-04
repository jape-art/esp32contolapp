package com.example.userserver.entity

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "users")
data class User(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(unique = true, nullable = false, length = 50)
    var username: String = "",

    @Column(nullable = false)
    var password: String = "",

    @Column(unique = true, nullable = false, length = 100)
    var email: String = "",

    @Column(length = 20)
    var phone: String = "",

    @Column(length = 100)
    var nickname: String = "",

    @Column(length = 500)
    var avatar: String = "",

    /** 角色: USER / ADMIN */
    @Column(nullable = false, length = 20)
    var role: String = "USER",

    /** 账号状态: ACTIVE / DISABLED / DELETED */
    @Column(nullable = false, length = 20)
    var status: String = "ACTIVE",

    /** 上次登录 IP */
    @Column(length = 50)
    var lastLoginIp: String = "",

    /** 上次登录时间 */
    var lastLoginTime: LocalDateTime? = null,

    /** 注册 IP */
    @Column(length = 50)
    var registerIp: String = "",

    val createdAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now(),
) {
    /** 是否为管理员 */
    val isAdmin: Boolean get() = role == "ADMIN"

    /** 是否启用 */
    val isActive: Boolean get() = status == "ACTIVE"

    @PreUpdate
    fun onUpdate() {
        updatedAt = LocalDateTime.now()
    }
}
