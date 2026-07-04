package com.example.userserver.security

import io.jsonwebtoken.*
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.*
import javax.crypto.SecretKey

@Component
class JwtTokenProvider(
    @Value("\${app.jwt.secret}") private val jwtSecret: String,
    @Value("\${app.jwt.expiration-ms}") private val expirationMs: Long,
    @Value("\${app.jwt.remember-me-ms}") private val rememberMeMs: Long,
) {
    private val key: SecretKey by lazy {
        Keys.hmacShaKeyFor(jwtSecret.toByteArray())
    }

    /** 生成 Token */
    fun generateToken(userId: Long, username: String, role: String, rememberMe: Boolean = false): String {
        val expiry = if (rememberMe) rememberMeMs else expirationMs
        val now = Date()
        return Jwts.builder()
            .subject(username)
            .claim("userId", userId)
            .claim("role", role)
            .issuedAt(now)
            .expiration(Date(now.time + expiry))
            .signWith(key)
            .compact()
    }

    /** 从 Token 中提取用户名 */
    fun getUsername(token: String): String {
        return parseClaims(token).subject
    }

    /** 从 Token 中提取用户 ID */
    fun getUserId(token: String): Long {
        return parseClaims(token).get("userId", Long::class.javaObjectType)
    }

    /** 从 Token 中提取角色 */
    fun getRole(token: String): String {
        return parseClaims(token).get("role", String::class.java) ?: "USER"
    }

    /** 验证 Token 是否有效 */
    fun validateToken(token: String): Boolean {
        return try {
            parseClaims(token)
            true
        } catch (e: JwtException) {
            false
        }
    }

    /** 获取过期时间 */
    fun getExpirationMs(rememberMe: Boolean): Long {
        return if (rememberMe) rememberMeMs else expirationMs
    }

    private fun parseClaims(token: String): Claims {
        return Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .payload
    }
}
