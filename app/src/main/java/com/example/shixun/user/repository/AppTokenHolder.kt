package com.example.shixun.user.repository

/**
 * 全局 Token 持有者
 * AuthViewModel 登录成功后写入，MqttController 等无需 Context 的地方读取
 */
object AppTokenHolder {
    private var _token: String? = null
    private var _baseUrl: String = "http://10.201.97.215:8080/"

    /** 当前 Token */
    val token: String? get() = _token

    /** user-server 地址 */
    val baseUrl: String get() = _baseUrl

    fun setToken(token: String?) { _token = token }
    fun setBaseUrl(url: String) { _baseUrl = url }
}
