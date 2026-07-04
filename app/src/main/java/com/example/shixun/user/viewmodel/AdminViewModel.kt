package com.example.shixun.user.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.shixun.user.model.*
import com.example.shixun.user.repository.RetrofitClient
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AdminUiState(
    val users: List<UserProfile> = emptyList(),
    val auditLogs: List<AuditLogItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val totalPages: Int = 0,
    val currentPage: Int = 0,
    val successMessage: String? = null,
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        loadUsers()
    }

    /** 加载用户列表 */
    fun loadUsers(page: Int = 0) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val response = RetrofitClient.api.listUsers(page = page, size = 20)
                if (response.isSuccessful && response.body()?.code == 200) {
                    val data = response.body()!!.data!!
                    _uiState.update {
                        it.copy(
                            users = data.content,
                            totalPages = data.totalPages,
                            currentPage = data.page,
                            isLoading = false,
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, error = response.body()?.message ?: "加载失败")
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = "网络错误：${e.localizedMessage}")
                }
            }
        }
    }

    /** 更新用户（管理员操作） */
    fun updateUser(userId: Long, request: UserUpdateRequest) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val response = RetrofitClient.api.adminUpdateUser(userId, request)
                if (response.isSuccessful && response.body()?.code == 200) {
                    loadUsers(_uiState.value.currentPage)
                    _uiState.update {
                        it.copy(successMessage = response.body()?.message ?: "更新成功")
                    }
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

    /** 删除/禁用用户 */
    fun deleteUser(userId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val response = RetrofitClient.api.deleteUser(userId)
                if (response.isSuccessful && response.body()?.code == 200) {
                    loadUsers(_uiState.value.currentPage)
                    _uiState.update {
                        it.copy(successMessage = response.body()?.message ?: "删除成功")
                    }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, error = response.body()?.message ?: "删除失败")
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = "网络错误：${e.localizedMessage}")
                }
            }
        }
    }

    /** 加载审计日志 */
    fun loadAuditLogs(page: Int = 0) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val response = RetrofitClient.api.getAuditLogs(page = page, size = 20)
                if (response.isSuccessful && response.body()?.code == 200) {
                    val data = response.body()!!.data!!
                    _uiState.update {
                        it.copy(
                            auditLogs = data.content,
                            totalPages = data.totalPages,
                            currentPage = data.page,
                            isLoading = false,
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, error = response.body()?.message ?: "加载失败")
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = "网络错误：${e.localizedMessage}")
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun clearSuccess() {
        _uiState.update { it.copy(successMessage = null) }
    }
}
