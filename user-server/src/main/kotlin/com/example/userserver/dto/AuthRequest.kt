package com.example.userserver.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

/** 注册请求 */
data class RegisterRequest(
    @field:NotBlank(message = "用户名不能为空")
    @field:Size(min = 3, max = 50, message = "用户名长度为3-50个字符")
    val username: String,

    @field:NotBlank(message = "密码不能为空")
    @field:Size(min = 6, max = 100, message = "密码长度为6-100个字符")
    val password: String,

    @field:NotBlank(message = "邮箱不能为空")
    @field:Email(message = "邮箱格式不正确")
    val email: String,

    val nickname: String = "",
)

/** 登录请求 */
data class LoginRequest(
    @field:NotBlank(message = "用户名不能为空")
    val username: String,

    @field:NotBlank(message = "密码不能为空")
    val password: String,

    /** 是否记住登录（30天有效） */
    val rememberMe: Boolean = false,
)

/** 登录响应 */
data class LoginResponse(
    val token: String,
    val expiresIn: Long,
    val user: UserProfile,
)

/** 用户公开信息 */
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

/** 用户更新请求（管理员） */
data class UserUpdateRequest(
    val nickname: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val role: String? = null,
    val status: String? = null,
)

/** 通用 API 响应 */
data class ApiResponse<T>(
    val code: Int = 200,
    val message: String = "success",
    val data: T? = null,
) {
    companion object {
        fun <T> success(data: T? = null, message: String = "success") =
            ApiResponse(200, message, data)

        fun <T> error(code: Int, message: String) =
            ApiResponse<T>(code, message, null)

        fun <T> error(code: Int, message: String, data: T?) =
            ApiResponse(code, message, data)
    }
}

/** 分页响应 */
data class PageResponse<T>(
    val content: List<T>,
    val totalElements: Long,
    val totalPages: Int,
    val page: Int,
    val size: Int,
)
