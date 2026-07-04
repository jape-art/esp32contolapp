package com.example.shixun.user.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shixun.ui.theme.ShiXunTheme
import com.example.shixun.user.model.UserProfile

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    role: String,
    onUpdateProfile: (nickname: String?, email: String?, phone: String?) -> Unit,
    onLogout: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onBack: () -> Unit,
    isLoading: Boolean,
    error: String?,
    onErrorDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isEditing by remember { mutableStateOf(false) }
    var editNickname by rememberSaveable { mutableStateOf("") }
    var editEmail by rememberSaveable { mutableStateOf("") }
    var editPhone by rememberSaveable { mutableStateOf("") }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
            onErrorDismiss()
        }
    }

    LaunchedEffect(userProfile) {
        userProfile?.let {
            if (!isEditing) {
                editNickname = it.nickname
                editEmail = it.email
                editPhone = it.phone
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("确认退出") },
            text = { Text("确定要退出登录吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                ) {
                    Text("确定", color = Color(0xFFD93025))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("取消")
                }
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier,
        containerColor = Color.Transparent,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF1A1B2E), Color(0xFF2D1B69)),
                    ),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState()),
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "返回",
                            tint = Color.White,
                        )
                    }
                    Text(
                        text = "个人中心",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Avatar
                    val displayName = userProfile?.nickname?.takeIf { it.isNotBlank() }
                        ?: userProfile?.username
                        ?: "U"
                    val initial = displayName.first().uppercase()

                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4A4DE6)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initial,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = userProfile?.nickname?.takeIf { it.isNotBlank() } ?: userProfile?.username ?: "未登录",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )

                    if (role.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = role,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF8B8FC1),
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Profile info card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White.copy(alpha = 0.08f),
                        ),
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            ProfileInfoRow(
                                label = "用户名",
                                value = userProfile?.username ?: "-",
                            )

                            if (isEditing) {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = editNickname,
                                    onValueChange = { editNickname = it },
                                    label = { Text("昵称") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = profileFieldColors(),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = editEmail,
                                    onValueChange = { editEmail = it },
                                    label = { Text("邮箱") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                    ),
                                    colors = profileFieldColors(),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = editPhone,
                                    onValueChange = { editPhone = it },
                                    label = { Text("手机") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                        keyboardType = KeyboardType.Phone,
                                    ),
                                    colors = profileFieldColors(),
                                )
                            } else {
                                Spacer(modifier = Modifier.height(8.dp))
                                ProfileInfoRow(
                                    label = "昵称",
                                    value = userProfile?.nickname?.takeIf { it.isNotBlank() } ?: "未设置",
                                )
                                ProfileInfoRow(
                                    label = "邮箱",
                                    value = userProfile?.email ?: "-",
                                )
                                ProfileInfoRow(
                                    label = "手机",
                                    value = userProfile?.phone?.takeIf { it.isNotBlank() } ?: "未设置",
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            ProfileInfoRow(
                                label = "角色",
                                value = role.ifBlank { userProfile?.role ?: "USER" },
                            )
                            ProfileInfoRow(
                                label = "注册时间",
                                value = userProfile?.createdAt ?: "-",
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Edit / Save button
                    if (isEditing) {
                        Button(
                            onClick = {
                                onUpdateProfile(
                                    editNickname,
                                    editEmail,
                                    editPhone,
                                )
                                isEditing = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4A4DE6),
                            ),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(24.dp),
                                )
                            } else {
                                Text("保存修改", fontSize = 16.sp)
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { isEditing = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = Color(0xFF8B8FC1),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("编辑资料", color = Color(0xFF8B8FC1))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Admin button (only for ADMIN)
                    if (role == "ADMIN") {
                        Button(
                            onClick = onNavigateToAdmin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2D1B69),
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("管理后台", color = Color.White)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Logout button
                    Button(
                        onClick = { showLogoutDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD93025),
                        ),
                    ) {
                        Text("退出登录", color = Color.White, fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.6f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun profileFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White.copy(alpha = 0.8f),
    focusedLabelColor = Color(0xFF8B8FC1),
    unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
    focusedBorderColor = Color(0xFF8B8FC1),
    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
    cursorColor = Color.White,
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ProfileScreenPreview() {
    ShiXunTheme {
        ProfileScreen(
            userProfile = UserProfile(
                id = 1L,
                username = "testuser",
                email = "test@example.com",
                phone = "13800138000",
                nickname = "测试用户",
                avatar = "",
                role = "ADMIN",
                createdAt = "2025-01-01",
            ),
            role = "ADMIN",
            onUpdateProfile = { _, _, _ -> },
            onLogout = {},
            onNavigateToAdmin = {},
            onBack = {},
            isLoading = false,
            error = null,
            onErrorDismiss = {},
        )
    }
}
