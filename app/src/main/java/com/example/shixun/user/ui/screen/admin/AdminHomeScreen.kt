package com.example.shixun.user.ui.screen.admin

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shixun.ui.components.AppColors
import com.example.shixun.user.model.AuditLogItem
import com.example.shixun.user.model.UserProfile
import com.example.shixun.user.model.UserUpdateRequest
import com.example.shixun.user.viewmodel.AdminUiState

@Composable
fun AdminHomeScreen(
    uiState: AdminUiState,
    onLoadUsers: (page: Int) -> Unit,
    onUpdateUser: (userId: Long, request: UserUpdateRequest) -> Unit,
    onDeleteUser: (userId: Long) -> Unit,
    onLoadAuditLogs: (page: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    // ─── Snackbar 事件处理 ──────────────────────────────────
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
        }
    }
    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1628),
                        Color(0xFF0F1D35),
                        Color(0xFF0A1628),
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            // ─── 顶部标题 + 返回按钮 ─────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        text = "← 返回",
                        color = AppColors.primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "管理后台",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.weight(1f))
                // 占位保持对称
                Spacer(modifier = Modifier.width(64.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ─── Tab 切换 ─────────────────────────────────────
            val tabTitles = listOf("用户管理", "审计日志")
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = AppColors.primary,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = AppColors.primary,
                        )
                    }
                },
                divider = {},
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            if (index == 0) onLoadUsers(0)
                            else onLoadAuditLogs(0)
                        },
                        text = {
                            Text(
                                text = title,
                                color = if (selectedTab == index) AppColors.primary else Color.White.copy(alpha = 0.5f),
                                fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ─── 内容区域 ─────────────────────────────────────
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (selectedTab) {
                    0 -> UserListTab(
                        users = uiState.users,
                        isLoading = uiState.isLoading,
                        currentPage = uiState.currentPage,
                        totalPages = uiState.totalPages,
                        onLoadPage = onLoadUsers,
                        onEditUser = { user ->
                            // 弹出编辑对话框由外部管理
                        },
                        onDeleteUser = onDeleteUser,
                    )
                    1 -> AuditLogTab(
                        auditLogs = uiState.auditLogs,
                        isLoading = uiState.isLoading,
                        currentPage = uiState.currentPage,
                        totalPages = uiState.totalPages,
                        onLoadPage = onLoadAuditLogs,
                    )
                }
            }
        }

        // ─── Snackbar ─────────────────────────────────────────
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = AppColors.darkCard,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
//  Tab1: 用户列表
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun UserListTab(
    users: List<UserProfile>,
    isLoading: Boolean,
    currentPage: Int,
    totalPages: Int,
    onLoadPage: (Int) -> Unit,
    onEditUser: (UserProfile) -> Unit,
    onDeleteUser: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (isLoading && users.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = AppColors.primary,
                    strokeWidth = 3.dp,
                )
            }
        } else if (users.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "暂无用户数据",
                    color = Color.White.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(users, key = { it.id }) { user ->
                    UserCard(
                        user = user,
                        onEdit = { onEditUser(user) },
                        onDelete = { onDeleteUser(user.id) },
                    )
                }
            }
        }

        // ─── 分页 ─────────────────────────────────────────────
        if (totalPages > 0) {
            PaginationBar(
                currentPage = currentPage,
                totalPages = totalPages,
                isLoading = isLoading,
                onPrevPage = { if (currentPage > 0) onLoadPage(currentPage - 1) },
                onNextPage = { if (currentPage < totalPages - 1) onLoadPage(currentPage + 1) },
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
//  用户卡片
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun UserCard(
    user: UserProfile,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val avatarChar = user.nickname.firstOrNull()?.toString()
        ?: user.username.firstOrNull()?.toString()
        ?: "?"

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.darkCard),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // ─── 头像区 ──────────────────────────────────────
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(AppColors.primary, AppColors.primaryDark),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = avatarChar,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // ─── 用户信息 ────────────────────────────────────
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.nickname.ifEmpty { user.username },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = user.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 角色标签
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (user.role == "ADMIN") AppColors.primary.copy(alpha = 0.2f)
                                else Color.White.copy(alpha = 0.1f),
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (user.role == "ADMIN") "管理员" else "用户",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (user.role == "ADMIN") AppColors.primary else Color.White.copy(alpha = 0.5f),
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = user.createdAt.take(10),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.4f),
                    )
                }
            }

            // ─── 操作按钮 ────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = AppColors.primary,
                    ),
                    modifier = Modifier.width(72.dp),
                ) {
                    Text(
                        text = "编辑",
                        fontSize = 13.sp,
                    )
                }
                Button(
                    onClick = onDelete,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.danger.copy(alpha = 0.85f),
                    ),
                    modifier = Modifier.width(72.dp),
                ) {
                    Text(
                        text = "禁用",
                        fontSize = 13.sp,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
//  Tab2: 审计日志
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun AuditLogTab(
    auditLogs: List<AuditLogItem>,
    isLoading: Boolean,
    currentPage: Int,
    totalPages: Int,
    onLoadPage: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (isLoading && auditLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = AppColors.primary,
                    strokeWidth = 3.dp,
                )
            }
        } else if (auditLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "暂无审计日志",
                    color = Color.White.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                items(auditLogs, key = { it.id }) { log ->
                    AuditLogTimelineItem(
                        log = log,
                        isLast = log == auditLogs.last(),
                    )
                }
            }
        }

        // ─── 分页 ─────────────────────────────────────────────
        if (totalPages > 0) {
            PaginationBar(
                currentPage = currentPage,
                totalPages = totalPages,
                isLoading = isLoading,
                onPrevPage = { if (currentPage > 0) onLoadPage(currentPage - 1) },
                onNextPage = { if (currentPage < totalPages - 1) onLoadPage(currentPage + 1) },
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
//  审计日志时间线条目
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun AuditLogTimelineItem(
    log: AuditLogItem,
    isLast: Boolean,
    modifier: Modifier = Modifier,
) {
    val actionColor = when (log.action) {
        "CREATE" -> AppColors.success
        "UPDATE" -> AppColors.primary
        "DELETE" -> AppColors.danger
        "LOGIN" -> AppColors.warning
        else -> Color.White.copy(alpha = 0.5f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp),
    ) {
        // ─── 时间线 ────────────────────────────────────────
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(24.dp),
        ) {
            // 圆点
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(actionColor),
            )
            // 竖线
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(80.dp)
                        .background(Color.White.copy(alpha = 0.1f)),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // ─── 日志内容 ──────────────────────────────────────
        Card(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF122A4A),
            ),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // 操作人 + 操作类型
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = log.operator,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(actionColor.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = log.actionDisplay,
                            style = MaterialTheme.typography.labelSmall,
                            color = actionColor,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 详情
                if (log.detail.isNotBlank()) {
                    Text(
                        text = log.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // IP + 时间
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (log.ipAddress.isNotBlank()) {
                        Text(
                            text = "IP: ${log.ipAddress}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.4f),
                        )
                    }
                    Text(
                        text = log.createdAt,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.4f),
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
//  分页组件
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun PaginationBar(
    currentPage: Int,
    totalPages: Int,
    isLoading: Boolean,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onPrevPage,
            enabled = currentPage > 0 && !isLoading,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = AppColors.primary,
            ),
        ) {
            Text("上一页")
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = "第 ${currentPage + 1} / ${totalPages} 页",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.width(16.dp))

        OutlinedButton(
            onClick = onNextPage,
            enabled = currentPage < totalPages - 1 && !isLoading,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = AppColors.primary,
            ),
        ) {
            Text("下一页")
        }
    }
}
