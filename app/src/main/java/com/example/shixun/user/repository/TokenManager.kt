package com.example.shixun.user.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.tokenStore: DataStore<Preferences> by preferencesDataStore(name = "auth_tokens")

/**
 * Token 持久化管理器。
 * 使用 DataStore 存储 JWT Token 和用户信息，应用重启后保留登录状态。
 */
class TokenManager(private val context: Context) {

    companion object {
        private val KEY_TOKEN = stringPreferencesKey("jwt_token")
        private val KEY_USERNAME = stringPreferencesKey("username")
        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_ROLE = stringPreferencesKey("role")
    }

    /** 保存 Token 和用户信息 */
    suspend fun saveAuth(token: String, username: String, userId: Long, role: String) {
        context.tokenStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            prefs[KEY_USERNAME] = username
            prefs[KEY_USER_ID] = userId.toString()
            prefs[KEY_ROLE] = role
        }
    }

    /** 获取 Token 流 */
    val tokenFlow: Flow<String?> = context.tokenStore.data.map { it[KEY_TOKEN] }

    /** 获取用户名流 */
    val usernameFlow: Flow<String?> = context.tokenStore.data.map { it[KEY_USERNAME] }

    /** 获取角色流 */
    val roleFlow: Flow<String?> = context.tokenStore.data.map { it[KEY_ROLE] }

    /** 同步获取 Token（挂起） */
    suspend fun getTokenSync(): String? {
        return context.tokenStore.data.first()[KEY_TOKEN]
    }

    /** 清除所有已存信息（登出） */
    suspend fun clear() {
        context.tokenStore.edit { it.clear() }
    }

    /** 是否已登录 */
    suspend fun isLoggedIn(): Boolean {
        return getTokenSync() != null
    }
}
