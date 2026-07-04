package com.example.shixun.user.model

import com.google.gson.annotations.SerializedName

/** 通用 API 响应 */
data class ApiResponse<T>(
    val code: Int = 200,
    val message: String = "success",
    val data: T? = null,
)

/** 登录请求 */
data class LoginRequest(
    val username: String,
    val password: String,
    val rememberMe: Boolean = false,
)

/** 注册请求 */
data class RegisterRequest(
    val username: String,
    val password: String,
    val email: String,
    val nickname: String = "",
)

/** 登录响应 */
data class LoginResponse(
    val token: String,
    val expiresIn: Long,
    val user: UserProfile,
)

/** 用户信息 */
data class UserProfile(
    val id: Long,
    val username: String,
    val email: String,
    val phone: String = "",
    val nickname: String = "",
    val avatar: String = "",
    val role: String,
    val createdAt: String,
)

/** 用户更新请求 */
data class UserUpdateRequest(
    val nickname: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val role: String? = null,
    val status: String? = null,
)

/** 分页响应 */
data class PageResponse<T>(
    val content: List<T>,
    val totalElements: Long,
    val totalPages: Int,
    val page: Int,
    val size: Int,
)

/** 审计日志条目 */
data class AuditLogItem(
    val id: Long,
    val operator: String,
    val action: String,
    val targetType: String,
    val targetId: Long? = null,
    val detail: String = "",
    val ipAddress: String = "",
    val createdAt: String = "",
) {
    val actionDisplay: String get() = when (action) {
        "CREATE" -> "创建"
        "UPDATE" -> "修改"
        "DELETE" -> "删除"
        "LOGIN" -> "登录"
        else -> action
    }
}
