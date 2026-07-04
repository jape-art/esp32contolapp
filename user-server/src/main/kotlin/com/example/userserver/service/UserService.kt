package com.example.userserver.service

import com.example.userserver.dto.*
import com.example.userserver.entity.User
import com.example.userserver.repository.UserRepository
import com.example.userserver.security.UserPrincipal
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val auditService: AuditService,
) {
    private val defaultAvatar = "https://ui-avatars.com/api/?background=4A90D9&color=fff&name="

    // ─── 注册 ────────────────────────────────────────

    @Transactional
    fun register(request: RegisterRequest, ip: String): UserProfile {
        // 检查重名
        if (userRepository.existsByUsername(request.username)) {
            throw BusinessException("用户名已存在")
        }
        if (userRepository.existsByEmail(request.email)) {
            throw BusinessException("邮箱已被注册")
        }

        val nickname = request.nickname.ifBlank { request.username }
        val avatar = "$defaultAvatar$nickname"

        val user = User(
            username = request.username,
            password = passwordEncoder.encode(request.password),
            email = request.email,
            nickname = nickname,
            avatar = avatar,
            registerIp = ip,
        ).let { userRepository.save(it) }

        auditService.log(
            operator = user.username,
            operatorId = user.id,
            action = "CREATE",
            targetType = "USER",
            targetId = user.id,
            detail = "用户注册：${user.username} / ${user.email}",
            ipAddress = ip,
        )

        return user.toProfile()
    }

    // ─── 登录 ────────────────────────────────────────

    @Transactional
    fun login(request: LoginRequest, ip: String): User {
        val user = userRepository.findByUsername(request.username)
            .orElseThrow { BusinessException("用户名或密码错误") }

        if (user.status == "DISABLED") {
            throw BusinessException("账号已被禁用")
        }
        if (user.status == "DELETED") {
            throw BusinessException("账号不存在")
        }

        if (!passwordEncoder.matches(request.password, user.password)) {
            throw BusinessException("用户名或密码错误")
        }

        // 更新登录信息
        user.lastLoginIp = ip
        user.lastLoginTime = java.time.LocalDateTime.now()
        userRepository.save(user)

        auditService.log(
            operator = user.username,
            operatorId = user.id,
            action = "LOGIN",
            targetType = "USER",
            targetId = user.id,
            detail = "用户登录",
            ipAddress = ip,
        )

        return user
    }

    // ─── 个人信息 ────────────────────────────────────

    fun getProfile(userId: Long): UserProfile {
        val user = userRepository.findById(userId)
            .orElseThrow { BusinessException("用户不存在") }
        return user.toProfile()
    }

    @Transactional
    fun updateProfile(userId: Long, request: UserUpdateRequest, ip: String): UserProfile {
        val user = userRepository.findById(userId)
            .orElseThrow { BusinessException("用户不存在") }

        request.nickname?.let { user.nickname = it }
        request.email?.let {
            if (!userRepository.existsByEmail(it) || it == user.email) {
                user.email = it
            } else {
                throw BusinessException("邮箱已被使用")
            }
        }
        request.phone?.let { user.phone = it }

        val saved = userRepository.save(user)

        auditService.log(
            operator = saved.username,
            operatorId = saved.id,
            action = "UPDATE",
            targetType = "USER",
            targetId = saved.id,
            detail = "用户更新个人信息",
            ipAddress = ip,
        )

        return saved.toProfile()
    }

    // ─── 管理员：用户管理 ────────────────────────────

    fun listUsers(page: Int = 0, size: Int = 20): PageResponse<UserProfile> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        val result = userRepository.findByStatusNot("DELETED", pageable)
        return PageResponse(
            content = result.content.map { it.toProfile() },
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            page = result.number,
            size = result.size,
        )
    }

    @Transactional
    fun adminUpdateUser(userId: Long, request: UserUpdateRequest, ip: String): UserProfile {
        val user = userRepository.findById(userId)
            .orElseThrow { BusinessException("用户不存在") }

        val changes = mutableListOf<String>()
        request.nickname?.let { user.nickname = it; changes.add("昵称") }
        request.email?.let {
            if (!userRepository.existsByEmail(it) || it == user.email) {
                user.email = it; changes.add("邮箱")
            } else {
                throw BusinessException("邮箱已被使用")
            }
        }
        request.phone?.let { user.phone = it; changes.add("手机") }
        request.role?.let { user.role = it; changes.add("角色") }
        request.status?.let { user.status = it; changes.add("状态") }

        val saved = userRepository.save(user)
        val currentUser = getCurrentUser()

        auditService.log(
            operator = currentUser.username,
            operatorId = currentUser.userId,
            action = "UPDATE",
            targetType = "USER",
            targetId = saved.id,
            detail = "管理员修改用户 ${saved.username}：${changes.joinToString("、")}",
            ipAddress = ip,
        )

        return saved.toProfile()
    }

    @Transactional
    fun deleteUser(userId: Long, ip: String) {
        val user = userRepository.findById(userId)
            .orElseThrow { BusinessException("用户不存在") }

        user.status = "DELETED"
        userRepository.save(user)

        val currentUser = getCurrentUser()
        auditService.log(
            operator = currentUser.username,
            operatorId = currentUser.userId,
            action = "DELETE",
            targetType = "USER",
            targetId = user.id,
            detail = "管理员删除用户：${user.username}",
            ipAddress = ip,
        )
    }

    // ─── 辅助方法 ────────────────────────────────────

    private fun getCurrentUser(): UserPrincipal {
        val auth = SecurityContextHolder.getContext().authentication
        return auth?.principal as? UserPrincipal
            ?: throw BusinessException("未登录")
    }

    private fun User.toProfile() = UserProfile(
        id = id,
        username = username,
        email = email,
        phone = phone,
        nickname = nickname,
        avatar = avatar,
        role = role,
        createdAt = createdAt.toString(),
    )
}

/** 业务异常 */
class BusinessException(message: String) : RuntimeException(message)
