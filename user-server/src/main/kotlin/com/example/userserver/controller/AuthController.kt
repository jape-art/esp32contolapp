package com.example.userserver.controller

import com.example.userserver.dto.*
import com.example.userserver.security.JwtTokenProvider
import com.example.userserver.service.AuditService
import com.example.userserver.service.BusinessException
import com.example.userserver.service.UserService
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val userService: UserService,
    private val jwtTokenProvider: JwtTokenProvider,
    private val auditService: AuditService,
) {

    @PostMapping("/register")
    fun register(
        @Valid @RequestBody request: RegisterRequest,
        requestHttp: HttpServletRequest,
    ): ResponseEntity<ApiResponse<LoginResponse>> {
        return try {
            val ip = auditService.resolveIp(requestHttp)
            val profile = userService.register(request, ip)
            val token = jwtTokenProvider.generateToken(profile.id, profile.username, profile.role)

            ResponseEntity.ok(ApiResponse.success(LoginResponse(
                token = token,
                expiresIn = jwtTokenProvider.getExpirationMs(false),
                user = profile,
            ), "注册成功"))
        } catch (e: BusinessException) {
            ResponseEntity.badRequest().body(ApiResponse.error(400, e.message ?: "注册失败"))
        }
    }

    @PostMapping("/login")
    fun login(
        @Valid @RequestBody request: LoginRequest,
        requestHttp: HttpServletRequest,
    ): ResponseEntity<ApiResponse<LoginResponse>> {
        return try {
            val ip = auditService.resolveIp(requestHttp)
            val user = userService.login(request, ip)
            val profile = userService.getProfile(user.id)
            val token = jwtTokenProvider.generateToken(
                userId = user.id,
                username = user.username,
                role = user.role,
                rememberMe = request.rememberMe,
            )

            ResponseEntity.ok(ApiResponse.success(LoginResponse(
                token = token,
                expiresIn = jwtTokenProvider.getExpirationMs(request.rememberMe),
                user = profile,
            ), "登录成功"))
        } catch (e: BusinessException) {
            ResponseEntity.badRequest().body(ApiResponse.error(401, e.message ?: "登录失败"))
        }
    }
}
