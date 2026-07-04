package com.example.shixun.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.shixun.model.EnvAnalysis
import com.example.shixun.model.Level

// ─── Color Palette ──────────────────────────────────────────────

object AppColors {
    val primary = Color(0xFF1E63E9)
    val primaryDark = Color(0xFF17345F)
    val accent = Color(0xFF0F8A5F)
    val warning = Color(0xFFDB7B17)
    val danger = Color(0xFFD93025)
    val success = Color(0xFF188C62)
    val bgGradientStart = Color(0xFFE8F1FF)
    val bgGradientMid = Color(0xFFF8FBFF)
    val cardWhite = Color.White
    val textPrimary = Color(0xFF1A2A3A)
    val textSecondary = Color(0xFF55708F)
    val textMuted = Color(0xFF6B7280)
    val darkCard = Color(0xFF12345A)
    val divider = Color(0xFFE0E4EA)

    fun levelColor(level: Level): Color = when (level) {
        Level.EXCELLENT -> Color(0xFF188C62)
        Level.GOOD -> Color(0xFF1E63E9)
        Level.FAIR -> Color(0xFFDB7B17)
        Level.WARNING -> Color(0xFFD97730)
        Level.DANGER -> Color(0xFFD93025)
    }

    fun scoreColor(score: Int): Color = when {
        score >= 80 -> success
        score >= 60 -> Color(0xFF3A9D6A)
        score >= 40 -> warning
        score >= 20 -> Color(0xFFD97730)
        else -> danger
    }
}

// ─── Status Card ────────────────────────────────────────────────

@Composable
fun StatusCard(
    status: String,
    lastMessage: String,
    modifier: Modifier = Modifier,
) {
    val isConnected = status.contains("已连接")
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.darkCard),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            color = if (isConnected) Color(0xFF54E0A3) else Color(0xFFFFB84C),
                            shape = CircleShape,
                        ),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = status,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "最近消息",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFAAC8ED),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = lastMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFF0F6FF),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ─── Section Card ───────────────────────────────────────────────

@Composable
fun SectionCard(
    title: String,
    accent: Color,
    icon: ImageVector? = null,
    collapsible: Boolean = false,
    defaultExpanded: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var expanded by remember { mutableStateOf(defaultExpanded) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(tween(300)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.cardWhite),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = if (collapsible) {
                    Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded }
                } else {
                    Modifier.fillMaxWidth()
                },
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 6.dp, height = 22.dp)
                        .background(accent, RoundedCornerShape(50)),
                )
                Spacer(modifier = Modifier.width(10.dp))
                icon?.let {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = AppColors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (collapsible) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "收起" else "展开",
                        tint = AppColors.textMuted,
                    )
                }
            }
            if (expanded) {
                Spacer(modifier = Modifier.height(16.dp))
                content()
            }
        }
    }
}

// ─── Metric Card ────────────────────────────────────────────────

@Composable
fun MetricCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = color,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = AppColors.textPrimary,
                fontWeight = FontWeight.Bold,
            )
            subtitle?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = color.copy(alpha = 0.8f),
                )
            }
        }
    }
}

// ─── Status Pill ────────────────────────────────────────────────

@Composable
fun StatusPill(
    title: String,
    active: Boolean,
    activeText: String,
    inactiveText: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (active) Color(0xFFE7F7EF) else Color(0xFFF4F5F7),
        ),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = AppColors.textMuted,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (active) activeText else inactiveText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (active) AppColors.success else AppColors.textMuted,
            )
        }
    }
}

// ─── Switch Row ─────────────────────────────────────────────────

@Composable
fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.textPrimary,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.textMuted,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// ─── Config Field ───────────────────────────────────────────────

@Composable
fun ConfigField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
    )
}

// ─── AI Analysis Card ───────────────────────────────────────────

@Composable
fun AiAnalysisCard(
    analysis: EnvAnalysis?,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onSwitchAiMode: () -> Unit,
    isCloudMode: Boolean,
    modifier: Modifier = Modifier,
) {
    // Animated progress for health score
    val targetScore = analysis?.healthScore ?: 0
    val animatedScore by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetScore.toFloat(),
        animationSpec = tween(800),
    )

    SectionCard(
        title = "AI 环境分析",
        accent = Color(0xFF7C3AED),
        icon = Icons.Default.Analytics,
        modifier = modifier,
    ) {
        // Mode switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Color(0xFFF8F9FB),
                    RoundedCornerShape(12.dp),
                )
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val localMod = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (!isCloudMode) AppColors.primary else Color.Transparent)
                .clickable { if (isCloudMode) onSwitchAiMode() }
                .padding(vertical = 8.dp)

            val cloudMod = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isCloudMode) AppColors.primary else Color.Transparent)
                .clickable { if (!isCloudMode) onSwitchAiMode() }
                .padding(vertical = 8.dp)

            Box(
                modifier = localMod,
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "🧠 本地分析",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (!isCloudMode) Color.White else AppColors.textMuted,
                )
            }
            Box(
                modifier = cloudMod,
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "☁️ 云端 AI",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (isCloudMode) Color.White else AppColors.textMuted,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = AppColors.primary,
                    trackColor = AppColors.primary.copy(alpha = 0.15f),
                    strokeCap = StrokeCap.Round,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isCloudMode) "正在调用云端 AI 分析..." else "正在分析环境数据...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.textMuted,
                )
            }
        } else if (analysis != null) {
            // Health score gauge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .border(
                                width = 4.dp,
                                color = AppColors.scoreColor(targetScore),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${targetScore}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.scoreColor(targetScore),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "健康分",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppColors.textMuted,
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = analysis.summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AppColors.textPrimary,
                        fontWeight = FontWeight.Medium,
                    )
                    if (analysis.isAICloudResult) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "☁️ 云端 AI 分析",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.primary,
                        )
                    }
                }
            }

            // Three-indicator levels
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LevelBadge("温度", analysis.tempLevel, Modifier.weight(1f))
                LevelBadge("湿度", analysis.humidityLevel, Modifier.weight(1f))
                LevelBadge("光照", analysis.lightLevel, Modifier.weight(1f))
            }

            // Suggestions
            if (analysis.suggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = AppColors.divider)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "📋 智能建议",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.textPrimary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                analysis.suggestions.forEach { suggestion ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge,
                            color = AppColors.primary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.textPrimary,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "点击下方按钮开始分析环境数据",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AppColors.textMuted,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onRefresh,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
            ) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (analysis == null) "开始分析" else "刷新分析")
            }
            OutlinedButton(
                onClick = onSwitchAiMode,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isCloudMode) "切本地" else "切云端")
            }
        }
    }
}

// ─── Level Badge ────────────────────────────────────────────────

@Composable
private fun LevelBadge(
    label: String,
    level: Level,
    modifier: Modifier = Modifier,
) {
    val color = AppColors.levelColor(level)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.1f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = level.label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AppColors.textMuted,
        )
    }
}

// ─── Environmental Metric Grid ──────────────────────────────────

@Composable
fun EnvMetricsGrid(
    temp: Int,
    hum: Int,
    light: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard(
                modifier = Modifier.weight(1f),
                label = "温度",
                value = "${temp}°C",
                color = Color(0xFFB84E2E),
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                label = "湿度",
                value = "${hum}%",
                color = Color(0xFF1573D6),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard(
                modifier = Modifier.weight(1f),
                label = "光照",
                value = light.toString(),
                color = Color(0xFFDB7B17),
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                label = "报警",
                value = "正常",
                color = Color(0xFF188C62),
            )
        }
    }
}