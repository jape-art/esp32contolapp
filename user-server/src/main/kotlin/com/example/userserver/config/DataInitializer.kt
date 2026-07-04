package com.example.userserver.config

import com.example.userserver.entity.User
import com.example.userserver.repository.UserRepository
import org.springframework.boot.CommandLineRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

/**
 * 首次启动时创建默认管理员账号。
 */
@Component
class DataInitializer(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
) : CommandLineRunner {

    override fun run(vararg args: String?) {
        // 创建默认管理员（如果不存在）
        if (!userRepository.existsByUsername("admin")) {
            val admin = User(
                username = "admin",
                password = passwordEncoder.encode("admin123"),
                email = "admin@shixun.com",
                nickname = "系统管理员",
                role = "ADMIN",
                avatar = "https://ui-avatars.com/api/?background=4A90D9&color=fff&name=系统管理员",
            )
            userRepository.save(admin)
            println("✅ 默认管理员账号已创建: admin / admin123")
        }
    }
}
