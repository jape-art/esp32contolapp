package com.example.userserver.util

import java.security.SecureRandom
import java.util.*
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM 加密/解密工具
 * 密钥从环境变量 LLM_ENCRYPT_KEY 读取，若未设置则使用默认密钥（仅用于开发）
 */
object AESUtil {
    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH = 128
    private const val IV_LENGTH = 12

    private val secretKey: SecretKeySpec by lazy {
        val keyStr = System.getenv("LLM_ENCRYPT_KEY") ?: DEFAULT_KEY
        val keyBytes = keyStr.padEnd(32, '0').take(32).toByteArray()
        SecretKeySpec(keyBytes, "AES")
    }

    /** 加密，返回 Base64 编码字符串 */
    fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(ALGORITHM)
        val iv = ByteArray(IV_LENGTH).apply { SecureRandom().nextBytes(this) }
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        // iv + cipherText
        val combined = iv + cipherText
        return Base64.getEncoder().encodeToString(combined)
    }

    /** 解密 */
    fun decrypt(encryptedBase64: String): String {
        val combined = Base64.getDecoder().decode(encryptedBase64)
        val iv = combined.copyOfRange(0, IV_LENGTH)
        val cipherText = combined.copyOfRange(IV_LENGTH, combined.size)
        val cipher = Cipher.getInstance(ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        return String(cipher.doFinal(cipherText), Charsets.UTF_8)
    }

    // 开发默认密钥，生产环境必须通过环境变量 LLM_ENCRYPT_KEY 设置
    private const val DEFAULT_KEY = "ShiXunDevDefaultKey2026!!"
}
