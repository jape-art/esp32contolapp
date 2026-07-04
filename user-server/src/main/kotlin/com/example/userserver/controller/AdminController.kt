package com.example.userserver.controller

import com.example.userserver.dto.*
import com.example.userserver.entity.AuditLog
import com.example.userserver.security.UserPrincipal
import com.example.userserver.service.AuditService
import com.example.userserver.service.BusinessException
import com.example.userserver.service.UserService
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/admin")
class AdminController(
    private val userService: UserService,
    private val auditService: AuditService,
) {

    @GetMapping("/users")
    fun listUsers(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<ApiResponse<PageResponse<UserProfile>>> {
        val result = userService.listUsers(page, size)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @PutMapping("/users/{id}")
    fun updateUser(
        @PathVariable id: Long,
        @RequestBody request: UserUpdateRequest,
        requestHttp: HttpServletRequest,
    ): ResponseEntity<ApiResponse<UserProfile>> {
        return try {
            val ip = auditService.resolveIp(requestHttp)
            val profile = userService.adminUpdateUser(id, request, ip)
            ResponseEntity.ok(ApiResponse.success(profile, "更新成功"))
        } catch (e: BusinessException) {
            ResponseEntity.badRequest().body(ApiResponse.error(400, e.message ?: "更新失败"))
        }
    }

    @DeleteMapping("/users/{id}")
    fun deleteUser(
        @PathVariable id: Long,
        requestHttp: HttpServletRequest,
    ): ResponseEntity<ApiResponse<Unit>> {
        return try {
            val ip = auditService.resolveIp(requestHttp)
            userService.deleteUser(id, ip)
            ResponseEntity.ok(ApiResponse.success(message = "删除成功"))
        } catch (e: BusinessException) {
            ResponseEntity.badRequest().body(ApiResponse.error(400, e.message ?: "删除失败"))
        }
    }

    @GetMapping("/audit-logs")
    fun getAuditLogs(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<ApiResponse<PageResponse<AuditLog>>> {
        val result = auditService.getLogs(page, size)
        val pageResp = PageResponse(
            content = result.content,
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            page = result.number,
            size = result.size,
        )
        return ResponseEntity.ok(ApiResponse.success(pageResp))
    }
}
