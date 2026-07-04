package com.example.shixun.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.shixun.model.AiChatMessage
import com.example.shixun.model.DeviceState
import com.example.shixun.model.EnvAnalysis
import com.example.shixun.model.OneNetConfig
import com.example.shixun.ui.components.AiAnalysisCard
import com.example.shixun.ui.components.AiChatCard
import com.example.shixun.ui.components.AppColors
import com.example.shixun.ui.components.ConfigField
import com.example.shixun.ui.components.SectionCard
import com.example.shixun.ui.components.StatusCard
import com.example.shixun.ui.theme.ShiXunTheme
import kotlinx.coroutines.launch

@Composable
fun SmartHomeScreen(
    modifier: Modifier = Modifier,
    state: DeviceState,
    onConnect: (OneNetConfig) -> Unit,
    onDisconnect: () -> Unit,
    onLed1Changed: (Boolean) -> Unit,
    onAlarmChanged: (Boolean) -> Unit,
    onTemperatureChanged: (Int) -> Unit,
    onHumidityChanged: (Int) -> Unit,
    onLightChanged: (Int) -> Unit,
    onPublish: () -> Unit,
    onQuery: () -> Unit,
    aiAnalysis: EnvAnalysis?,
    isAiLoading: Boolean,
    isCloudMode: Boolean,
    onRefreshAiAnalysis: () -> Unit,
    onSwitchAiMode: () -> Unit,
    // ─── AI Chat ─────────────────────────────────────────────
    chatMessages: List<AiChatMessage>,
    chatInput: String,
    onChatInputChanged: (String) -> Unit,
    onChatSend: () -> Unit,
    isChatLoading: Boolean,
    // ─── Voice ──────────────────────────────────────────────
    isVoiceAvailable: Boolean = false,
    isListening: Boolean = false,
    partialText: String = "",
    onMicClick: () -> Unit = {},
    onCancelVoice: () -> Unit = {},
    // ─── User ───────────────────────────────────────────────
    onProfileClick: () -> Unit = {},
) {
    val defaultConfig = OneNetConfig()
    var token by rememberSaveable { mutableStateOf(defaultConfig.token) }
    var productId by rememberSaveable { mutableStateOf(defaultConfig.productId) }
    var deviceName by rememberSaveable { mutableStateOf(defaultConfig.deviceName) }
    var pollInterval by rememberSaveable { mutableStateOf(defaultConfig.pollIntervalMs.toString()) }
    var temperatureInput by rememberSaveable { mutableStateOf(state.temp.toString()) }
    var humidityInput by rememberSaveable { mutableStateOf(state.hum.toString()) }
    var lightInput by rememberSaveable { mutableStateOf(state.light.toString()) }

    LaunchedEffect(state.temp) { temperatureInput = state.temp.toString() }
    LaunchedEffect(state.hum) { humidityInput = state.hum.toString() }
    LaunchedEffect(state.light) { lightInput = state.light.toString() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(AppColors.bgGradientStart, AppColors.bgGradientMid, Color.White),
                ),
            )
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ─── Header ──────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ESP32 智能家居远程控制",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.primaryDark,
                )
                Text(
                    text = "基于 OneNET HTTP API · 环境 AI 分析",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AppColors.textSecondary,
                )
            }
            OutlinedButton(
                onClick = onProfileClick,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("个人中心", style = MaterialTheme.typography.labelMedium)
            }
        }

        // ─── Connection Status ───────────────────────────────────
        StatusCard(status = state.statusText, lastMessage = state.lastMessage)

        // ─── Dashboard ───────────────────────────────────────────
        SectionCard(
            title = "实时仪表盘",
            accent = Color(0xFF5B3FD9),
            icon = Icons.Default.Notifications,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.example.shixun.ui.components.MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "温度",
                    value = "${state.temp}°C",
                    color = Color(0xFFB84E2E),
                )
                com.example.shixun.ui.components.MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "湿度",
                    value = "${state.hum}%",
                    color = Color(0xFF1573D6),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.example.shixun.ui.components.MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "光照",
                    value = state.light.toString(),
                    color = Color(0xFFDB7B17),
                )
                com.example.shixun.ui.components.MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "报警",
                    value = if (state.alarm) "⚠ 已触发" else "✅ 正常",
                    color = if (state.alarm) AppColors.danger else AppColors.success,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.example.shixun.ui.components.StatusPill(
                    modifier = Modifier.weight(1f),
                    title = "Led1",
                    active = state.led1,
                    activeText = "💡 开启",
                    inactiveText = "🌑 关闭",
                )
                com.example.shixun.ui.components.StatusPill(
                    modifier = Modifier.weight(1f),
                    title = "Led2",
                    active = state.led2,
                    activeText = "💡 开启",
                    inactiveText = "🌑 关闭",
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.example.shixun.ui.components.StatusPill(
                    modifier = Modifier.weight(1f),
                    title = "Led3",
                    active = state.led3,
                    activeText = "💡 开启",
                    inactiveText = "🌑 关闭",
                )
                com.example.shixun.ui.components.StatusPill(
                    modifier = Modifier.weight(1f),
                    title = "Led4",
                    active = state.led4,
                    activeText = "💡 开启",
                    inactiveText = "🌑 关闭",
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.example.shixun.ui.components.StatusPill(
                    modifier = Modifier.weight(1f),
                    title = "API",
                    active = state.statusText.contains("已连接"),
                    activeText = "📡 在线",
                    inactiveText = "🔌 离线",
                )
                com.example.shixun.ui.components.StatusPill(
                    modifier = Modifier.weight(1f),
                    title = "报警",
                    active = state.alarm,
                    activeText = "⚠ 已触发",
                    inactiveText = "✅ 正常",
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onQuery,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("🔍 查询设备属性")
                }
                Button(
                    onClick = onPublish,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent),
                ) {
                    Text("🔄 上报状态")
                }
            }
        }

        // ─── Remote Control ──────────────────────────────────────
        SectionCard(
            title = "远程控制",
            accent = Color(0xFF12866A),
            icon = Icons.Default.Settings,
        ) {
            com.example.shixun.ui.components.SwitchRow(
                title = "照明 Led1",
                subtitle = "远程控制第一路灯光开关",
                checked = state.led1,
                onCheckedChange = onLed1Changed,
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            com.example.shixun.ui.components.SwitchRow(
                title = "报警 Alarm",
                subtitle = "远程切换告警状态",
                checked = state.alarm,
                onCheckedChange = onAlarmChanged,
            )
        }

        // ─── Environment Data Input ──────────────────────────────
        SectionCard(
            title = "环境数据录入",
            accent = Color(0xFFC86D1A),
            collapsible = true,
            defaultExpanded = false,
        ) {
            OutlinedTextField(
                value = temperatureInput,
                onValueChange = {
                    temperatureInput = it
                    it.toIntOrNull()?.let(onTemperatureChanged)
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("温度值 (-40 ~ 125 °C)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = humidityInput,
                onValueChange = {
                    humidityInput = it
                    it.toIntOrNull()?.let(onHumidityChanged)
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("湿度值 (0 ~ 100 %)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = lightInput,
                onValueChange = {
                    lightInput = it
                    it.toIntOrNull()?.let(onLightChanged)
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("光照值 (0 ~ 4095)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onPublish,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("上报当前温湿度与光照")
            }
        }

        // ─── AI Environmental Analysis ───────────────────────────
        AiAnalysisCard(
            analysis = aiAnalysis,
            isLoading = isAiLoading,
            onRefresh = onRefreshAiAnalysis,
            onSwitchAiMode = onSwitchAiMode,
            isCloudMode = isCloudMode,
        )

        // ─── AI Natural Language Chat ────────────────────────────
        AiChatCard(
            messages = chatMessages,
            inputText = chatInput,
            onInputChanged = onChatInputChanged,
            onSend = onChatSend,
            isLoading = isChatLoading,
            isVoiceAvailable = isVoiceAvailable,
            isListening = isListening,
            partialText = partialText,
            onMicClick = onMicClick,
            onCancelVoice = onCancelVoice,
        )

        // ─── Connection Config ───────────────────────────────────
        SectionCard(
            title = "连接配置",
            accent = Color(0xFF2457C5),
            icon = Icons.Default.Settings,
            collapsible = true,
            defaultExpanded = false,
        ) {
            ConfigField("Auth Token", token) { token = it }
            ConfigField("产品 ID", productId) { productId = it }
            ConfigField("设备名称", deviceName) { deviceName = it }
            ConfigField("轮询间隔 (ms)", pollInterval) { pollInterval = it }

            Text(
                text = "Token 已在 OneNET 平台生成，默认值已预填。\nGET: 查询设备属性 | POST: 设置设备属性",
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.textMuted,
                modifier = Modifier.padding(bottom = 12.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = {
                        onConnect(
                            OneNetConfig(
                                token = token,
                                productId = productId.trim(),
                                deviceName = deviceName.trim(),
                                pollIntervalMs = pollInterval.toLongOrNull() ?: 3000L,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary),
                ) {
                    Text("启动")
                }
                TextButton(
                    onClick = onDisconnect,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("停止")
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SmartHomePreview() {
    ShiXunTheme {
        SmartHomeScreen(
            state = DeviceState(
                led1 = true,
                led2 = false,
                led3 = true,
                led4 = false,
                alarm = false,
                temp = 26,
                hum = 40,
                light = 2000,
                statusText = "已连接 OneNET",
                lastMessage = """{"code":0,"data":[...],"msg":"success"}""",
            ),
            onConnect = {},
            onDisconnect = {},
            onLed1Changed = {},
            onAlarmChanged = {},
            onTemperatureChanged = {},
            onHumidityChanged = {},
            onLightChanged = {},
            onPublish = {},
            onQuery = {},
            aiAnalysis = null,
            isAiLoading = false,
            isCloudMode = false,
            onRefreshAiAnalysis = {},
            onSwitchAiMode = {},
            chatMessages = emptyList(),
            chatInput = "",
            onChatInputChanged = {},
            onChatSend = {},
            isChatLoading = false,
        )
    }
}
