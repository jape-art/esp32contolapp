package com.example.shixun.user.api

import com.example.shixun.user.model.*
import retrofit2.Response
import retrofit2.http.*

/** 用户管理 REST API 接口 */
interface UserApi {

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<LoginResponse>>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<LoginResponse>>

    @GET("api/profile")
    suspend fun getProfile(): Response<ApiResponse<UserProfile>>

    @PUT("api/profile")
    suspend fun updateProfile(@Body request: UserUpdateRequest): Response<ApiResponse<UserProfile>>

    @GET("api/admin/users")
    suspend fun listUsers(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
    ): Response<ApiResponse<PageResponse<UserProfile>>>

    @PUT("api/admin/users/{id}")
    suspend fun adminUpdateUser(
        @Path("id") id: Long,
        @Body request: UserUpdateRequest,
    ): Response<ApiResponse<UserProfile>>

    @DELETE("api/admin/users/{id}")
    suspend fun deleteUser(@Path("id") id: Long): Response<ApiResponse<Unit>>

    @GET("api/admin/audit-logs")
    suspend fun getAuditLogs(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
    ): Response<ApiResponse<PageResponse<AuditLogItem>>>

    // ─── AI Chat ───

    /** 对话 (OpenAI 兼容) */
    @POST("api/chat/completions")
    suspend fun chat(@Body request: ChatCompletionRequest): Response<ApiResponse<ChatCompletionResponse>>

    /** 意图识别 */
    @POST("api/chat/recognize")
    suspend fun recognize(@Body body: Map<String, String>): Response<ApiResponse<IntentResult>>

    /** 推送环境数据 */
    @POST("api/report/push")
    suspend fun pushEnvironment(@Body body: Map<String, Double?>): Response<ApiResponse<Unit>>
}
