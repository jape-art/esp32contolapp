package com.example.userserver.controller

import com.example.userserver.dto.*
import com.example.userserver.security.UserPrincipal
import com.example.userserver.service.AuditService
import com.example.userserver.service.BusinessException
import com.example.userserver.service.UserService
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/profile")
class ProfileController(
    private val userService: UserService,
    private val auditService: AuditService,
) {

    @GetMapping
    fun getProfile(
        @AuthenticationPrincipal principal: UserPrincipal,
    ): ResponseEntity<ApiResponse<UserProfile>> {
        return try {
            val profile = userService.getProfile(principal.userId)
            ResponseEntity.ok(ApiResponse.success(profile))
        } catch (e: BusinessException) {
            ResponseEntity.badRequest().body(ApiResponse.error(404, e.message ?: "用户不存在"))
        }
    }

    @PutMapping
    fun updateProfile(
        @AuthenticationPrincipal principal: UserPrincipal,
        @RequestBody request: UserUpdateRequest,
        requestHttp: HttpServletRequest,
    ): ResponseEntity<ApiResponse<UserProfile>> {
        return try {
            val ip = auditService.resolveIp(requestHttp)
            val profile = userService.updateProfile(principal.userId, request, ip)
            ResponseEntity.ok(ApiResponse.success(profile, "更新成功"))
        } catch (e: BusinessException) {
            ResponseEntity.badRequest().body(ApiResponse.error(400, e.message ?: "更新失败"))
        }
    }
}
