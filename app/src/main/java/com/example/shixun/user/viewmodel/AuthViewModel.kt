package com.example.shixun.user.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.shixun.user.model.*
import com.example.shixun.user.repository.AppTokenHolder
import com.example.shixun.user.repository.RetrofitClient
import com.example.shixun.user.repository.TokenManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoggedIn: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val userProfile: UserProfile? = null,
    val loginSuccess: Boolean = false,
    val registerSuccess: Boolean = false,
    val role: String = "",
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager(application)
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        // 检查是否已有登录态
        viewModelScope.launch {
            val loggedIn = tokenManager.isLoggedIn()
            if (loggedIn) {
                val token = tokenManager.getTokenSync()
                RetrofitClient.cachedToken = token
                AppTokenHolder.setToken(token)
                AppTokenHolder.setBaseUrl(RetrofitClient.baseUrl)
                val username = tokenManager.usernameFlow.first() ?: ""
                val role = tokenManager.roleFlow.first() ?: "USER"
                _uiState.update {
                    it.copy(isLoggedIn = true, role = role)
                }
                // 尝试加载个人信息
                loadProfile()
            }
        }
    }

    /** 登录 */
    fun login(username: String, password: String, rememberMe: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val response = RetrofitClient.api.login(
                    LoginRequest(username, password, rememberMe)
                )
                if (response.isSuccessful && response.body()?.code == 200) {
                    val data = response.body()!!.data!!
                    RetrofitClient.cachedToken = data.token
                    AppTokenHolder.setToken(data.token)
                    AppTokenHolder.setBaseUrl(RetrofitClient.baseUrl)
                    tokenManager.saveAuth(data.token, data.user.username, data.user.id, data.user.role)
                    _uiState.update {
                        it.copy(
                            isLoggedIn = true,
                            isLoading = false,
                            loginSuccess = true,
                            userProfile = data.user,
                            role = data.user.role,
                        )
                    }
                } else {
                    val msg = response.body()?.message ?: "登录失败"
                    _uiState.update { it.copy(isLoading = false, error = msg) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = "网络连接失败：${e.localizedMessage}")
                }
            }
        }
    }

    /** 注册 */
    fun register(username: String, password: String, email: String, nickname: String = "") {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val response = RetrofitClient.api.register(
                    RegisterRequest(username, password, email, nickname)
                )
                if (response.isSuccessful && response.body()?.code == 200) {
                    val data = response.body()!!.data!!
                    RetrofitClient.cachedToken = data.token
                    AppTokenHolder.setToken(data.token)
                    AppTokenHolder.setBaseUrl(RetrofitClient.baseUrl)
                    tokenManager.saveAuth(data.token, data.user.username, data.user.id, data.user.role)
                    _uiState.update {
                        it.copy(
                            isLoggedIn = true,
                            isLoading = false,
                            registerSuccess = true,
                            userProfile = data.user,
                            role = data.user.role,
                        )
                    }
                } else {
                    val msg = response.body()?.message ?: "注册失败"
                    _uiState.update { it.copy(isLoading = false, error = msg) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = "网络连接失败：${e.localizedMessage}")
                }
            }
        }
    }

    /** 加载个人信息 */
    fun loadProfile() {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.api.getProfile()
                if (response.isSuccessful && response.body()?.code == 200) {
                    val profile = response.body()!!.data
                    _uiState.update { it.copy(userProfile = profile) }
                }
            } catch (_: Exception) {
                // 静默处理
            }
        }
    }

    /** 更新个人信息 */
    fun updateProfile(nickname: String?, email: String?, phone: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val response = RetrofitClient.api.updateProfile(
                    UserUpdateRequest(nickname = nickname, email = email, phone = phone)
                )
                if (response.isSuccessful && response.body()?.code == 200) {
                    loadProfile()
                    _uiState.update { it.copy(isLoading = false) }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, error = response.body()?.message ?: "更新失败")
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = "网络错误：${e.localizedMessage}")
                }
            }
        }
    }

    /** 退出登录 */
    fun logout() {
        viewModelScope.launch {
            RetrofitClient.cachedToken = null
            AppTokenHolder.setToken(null)
            tokenManager.clear()
            _uiState.update { AuthUiState() }
        }
    }

    /** 清除错误 */
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    /** 重置登录成功标记 */
    fun resetLoginFlag() {
        _uiState.update { it.copy(loginSuccess = false, registerSuccess = false) }
    }
}
