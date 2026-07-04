package com.example.shixun

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.shixun.ai.CloudAiService
import com.example.shixun.ai.EnvAnalyzer
import com.example.shixun.ai.WeatherService
import com.example.shixun.model.AiChatMessage
import com.example.shixun.model.DeviceState
import com.example.shixun.model.EnvAnalysis
import com.example.shixun.mqtt.OneNetController
import com.example.shixun.speech.IFlytekRecognizerHelper
import com.example.shixun.ui.screen.SmartHomeScreen
import com.example.shixun.ui.theme.ShiXunTheme
import com.example.shixun.user.repository.ChatRepository
import com.example.shixun.user.ui.screen.LoginScreen
import com.example.shixun.user.ui.screen.RegisterScreen
import com.example.shixun.user.ui.screen.ProfileScreen
import com.example.shixun.user.ui.screen.admin.AdminHomeScreen
import com.example.shixun.user.viewmodel.AdminViewModel
import com.example.shixun.user.viewmodel.AuthViewModel
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // ─── Configure Cloud AI ────────────────────────────────
        CloudAiService.apiKey = "sk-xhcqawyqapohwfmerafyhkbsfekgphccobmiutpkmrfsfubn"
        CloudAiService.baseUrl = "https://api.siliconflow.cn/v1"
        CloudAiService.model = "Qwen/Qwen2.5-7B-Instruct"
        CloudAiService.enabled = true

        // ─── Initialize TTS ────────────────────────────────────
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.CHINESE
            }
        }

        setContent {
            ShiXunTheme {
                SmartHomeApp(tts = tts)
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}

/** 导航屏幕 */
private sealed class Screen {
    data object SmartHome : Screen()
    data object Login : Screen()
    data object Register : Screen()
    data object Profile : Screen()
    data object Admin : Screen()
}

@Composable
private fun SmartHomeApp(tts: TextToSpeech? = null) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val state = remember { mutableStateOf(DeviceState()) }
    val controller = remember {
        OneNetController(scope, state) { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // ─── Navigation ──────────────────────────────────────────
    var currentScreen by remember { mutableStateOf<Screen>(Screen.SmartHome) }

    // ─── User Module ─────────────────────────────────────────
    val authViewModel: AuthViewModel = viewModel()
    val authUiState by authViewModel.uiState.collectAsState()
    val adminViewModel: AdminViewModel = viewModel()
    val adminUiState by adminViewModel.uiState.collectAsState()

    // ─── AI Analysis State ───────────────────────────────────
    var aiAnalysis by remember { mutableStateOf<EnvAnalysis?>(null) }
    var isAiLoading by remember { mutableStateOf(false) }
    var isCloudMode by remember { mutableStateOf(false) }

    fun runAiAnalysis() {
        isAiLoading = true
        scope.launch {
            try {
                aiAnalysis = if (isCloudMode) {
                    CloudAiService.analyze(state.value)
                } else {
                    EnvAnalyzer.analyze(state.value.temp, state.value.hum, state.value.light)
                }
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("分析失败：${e.message}")
            } finally {
                isAiLoading = false
            }
        }
    }

    // ─── AI Chat State ──────────────────────────────────────
    val chatMessages = remember { mutableStateOf(listOf<AiChatMessage>()) }
    var chatInput by remember { mutableStateOf("") }
    var isChatLoading by remember { mutableStateOf(false) }

    /** 对话历史：[(用户, AI), ...]  用于 Prompt 上下文 */
    val conversationHistory = remember { mutableStateOf(listOf<Pair<String, String>>()) }

    // ─── Voice Recognition State ────────────────────────────
    val voiceAvailable = remember { IFlytekRecognizerHelper.isAvailable(context) }
    var isListening by remember { mutableStateOf(false) }
    var partialText by remember { mutableStateOf("") }
    val speechHelper = remember { IFlytekRecognizerHelper(context) }

    // ─── Permission Launcher ────────────────────────────────
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            speechHelper.startListening()
        } else {
            scope.launch { snackbarHostState.showSnackbar("需要麦克风权限才能使用语音识别") }
        }
    }

    // ─── Mic Click Handler ──────────────────────────────────
    fun onMicClick() {
        if (isListening) {
            speechHelper.stopListening()
            isListening = false
            partialText = ""
        } else {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED
            ) {
                speechHelper.startListening()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun onCancelVoice() {
        speechHelper.stopListening()
        isListening = false
        partialText = ""
    }

    /** 本地关键词 → 控制指令映射。匹配成功则直接调用 controller，无需经过 AI。 */
    data class ControlAction(val action: String, val label: String, val execute: () -> Unit)

    fun detectControlAction(input: String): ControlAction? {
        val s = input.lowercase().replace(Regex("\\s+"), "")
        return when {
            s.contains("打开灯光") || s.contains("开灯") || s.contains("灯光打开") || s == "开led1" ->
                ControlAction("led1_on", "灯光") { controller.updateLed1(true) }
            s.contains("关闭灯光") || s.contains("关灯") || s.contains("灯光关闭") || s == "关led1" ->
                ControlAction("led1_off", "灯光") { controller.updateLed1(false) }
            s.contains("打开蜂鸣") || s.contains("开蜂鸣") || s.contains("蜂鸣器开") || s.contains("开启报警") || s.contains("报警开") ->
                ControlAction("alarm_on", "蜂鸣器") { controller.updateAlarm(true) }
            s.contains("关闭蜂鸣") || s.contains("关蜂鸣") || s.contains("蜂鸣器关") || s.contains("关闭报警") || s.contains("报警关") ->
                ControlAction("alarm_off", "蜂鸣器") { controller.updateAlarm(false) }
            else -> null
        }
    }

    /** 检测是否为环境查询类意图 */
    fun isEnvQuery(input: String): Boolean {
        val keywords = listOf(
            "环境", "温度", "湿度", "光照", "传感器",
            "状态", "当前", "多少度", "检测", "情况", "现在",
            "分析", "湿度多少", "温度多少", "光强", "亮度",
        )
        return keywords.any { input.contains(it) }
    }

    /**
     * 检测是否为天气查询，提取目标地点。
     * @return 提取到的城市名称，如果不是天气查询则返回 null
     */
    fun detectWeatherQuery(input: String): String? {
        // 天气类关键词
        val weatherKeywords = listOf("天气", "气温", "天气预报", "今天天气", "明天天气", "查询天气")
        val s = input.lowercase().replace(Regex("\\s+"), "")
        val isWeatherQuery = weatherKeywords.any { s.contains(it) }
        if (!isWeatherQuery) return null

        // 提取中文字符串中的地点（2-4个汉字的地点名称）
        val match = Regex("""([\u4e00-\u9fa5]{2,4})(?:天气|气温|的天气|天气预报)""").find(s)
        val location = match?.groupValues?.get(1)

        // 如果用户说了"查询天气"但没有具体地点，返回空字符串表示需要地点
        return location
    }

    /** 将 DeviceState 转换为 AI 理解的自然语言 */
    fun buildDeviceContext(s: DeviceState): String {
        return "温度：${s.temp}°C，湿度：${s.hum}%，光照：${s.light}\n" +
            "Led1：${if (s.led1) "开启" else "关闭"}，" +
            "Led2：${if (s.led2) "开启" else "关闭"}，" +
            "Led3：${if (s.led3) "开启" else "关闭"}，" +
            "Led4：${if (s.led4) "开启" else "关闭"}\n" +
            "蜂鸣器/报警：${if (s.alarm) "已触发" else "正常"}，" +
            "人体感应：${if (s.body) "检测到人" else "无人"}"
    }

    fun handleChatSend() {
        val msg = chatInput.trim()
        if (msg.isBlank()) return

        // Add user message to UI
        val userMsg = AiChatMessage(role = AiChatMessage.Role.USER, content = msg)
        val updated = chatMessages.value.toMutableList()
        updated.add(userMsg)
        chatMessages.value = updated
        chatInput = ""
        isChatLoading = true

        val controlAction = detectControlAction(msg)
        val weatherLocation = detectWeatherQuery(msg)

        scope.launch {
            // ─── Step 1: 天气查询 → 调用 WeatherService ─────
            if (weatherLocation != null) {
                if (weatherLocation.isBlank()) {
                    // 说了"查询天气"但没有具体地点
                    val tip = "请告诉我您想查询哪个城市的天气，例如：查询天气北京"
                    val tipMsg = AiChatMessage(role = AiChatMessage.Role.AI, content = tip)
                    chatMessages.value = chatMessages.value + tipMsg
                    isChatLoading = false
                    tts?.speak(tip, TextToSpeech.QUEUE_FLUSH, null, "weather_tip")
                    return@launch
                }

                try {
                    val weather = WeatherService.queryWeather(weatherLocation)
                    val displayText = weather.toDisplayText()
                    val speechText = weather.toSpeechText()
                    val resultMsg = AiChatMessage(role = AiChatMessage.Role.AI, content = displayText)
                    chatMessages.value = chatMessages.value + resultMsg
                    isChatLoading = false

                    // TTS 播报
                    tts?.speak(speechText, TextToSpeech.QUEUE_FLUSH, null, "weather_${System.currentTimeMillis()}")
                } catch (e: WeatherService.WeatherException) {
                    val errMsg = "天气查询失败：${e.message}"
                    val errAiMsg = AiChatMessage(role = AiChatMessage.Role.AI, content = errMsg)
                    chatMessages.value = chatMessages.value + errAiMsg
                    isChatLoading = false
                    tts?.speak(errMsg, TextToSpeech.QUEUE_FLUSH, null, "weather_err")
                } catch (e: Exception) {
                    val errMsg = "网络异常，无法获取天气信息，请检查网络连接。"
                    val errAiMsg = AiChatMessage(role = AiChatMessage.Role.AI, content = errMsg)
                    chatMessages.value = chatMessages.value + errAiMsg
                    isChatLoading = false
                }
                return@launch
            }

            // ─── Step 2: 本地关键词匹配 → 直接发送控制指令 ────
            var controlFeedback = ""
            if (controlAction != null) {
                controlAction.execute.invoke()
                val verb = if (controlAction.action.endsWith("_on")) "已打开" else "已关闭"
                controlFeedback = "✅ $verb${controlAction.label}"
            }

            // ─── Step 3: 环境查询 → 注入实时设备状态 ──────────
            val ctx = if (isEnvQuery(msg)) buildDeviceContext(state.value) else ""

            // ─── Step 4: AI 对话回复 ──────────────────────────
            val aiReply: String
            if (authUiState.isLoggedIn) {
                // 已登录 → 使用 user-server 代理 LLM（支持意图识别）
                val chatResult = ChatRepository.chat(msg, conversationHistory.value)
                aiReply = chatResult.getOrElse { err ->
                    // user-server 失败时回退到 CloudAiService
                    CloudAiService.chat(msg, conversationHistory.value, ctx)
                }
            } else {
                aiReply = CloudAiService.chat(msg, conversationHistory.value, ctx)
            }

            // Combine reply
            val fullReply = if (controlFeedback.isNotEmpty()) {
                "$aiReply\n\n$controlFeedback"
            } else {
                aiReply
            }

            val aiMsg = AiChatMessage(role = AiChatMessage.Role.AI, content = fullReply)
            val final = chatMessages.value.toMutableList()
            final.add(aiMsg)
            chatMessages.value = final
            isChatLoading = false

            // Update conversation history (keep last 20 turns)
            val hist = conversationHistory.value.toMutableList()
            hist.add(Pair(msg, fullReply))
            if (hist.size > 20) hist.removeFirst()
            conversationHistory.value = hist

            // TTS voice output (speak aiReply only, not the feedback line)
            tts?.let { t ->
                if (aiReply.isNotBlank()) {
                    t.speak(aiReply, TextToSpeech.QUEUE_FLUSH, null, "ai_reply_${System.currentTimeMillis()}")
                }
            }
        }
    }

    // ─── Wire up speech callbacks ──────────────────────────
    speechHelper.onPartialResult = { partialText = it }
    speechHelper.onFinalResult = { text ->
        isListening = false
        partialText = ""
        chatInput = text
        handleChatSend()
    }
    speechHelper.onError = { msg, _ ->
        isListening = false
        partialText = ""
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }
    speechHelper.onListeningStarted = {
        isListening = true
        partialText = ""
    }
    speechHelper.onListeningStopped = {
        if (isListening) {
            isListening = false
            partialText = ""
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            speechHelper.destroy()
            controller.disconnect(silent = true)
        }
    }

    // ─── Screen Navigation ──────────────────────────────────
    when (currentScreen) {
        is Screen.Login -> {
            LoginScreen(
                onLogin = { username, password, rememberMe ->
                    authViewModel.login(username, password, rememberMe)
                },
                onNavigateToRegister = { currentScreen = Screen.Register },
                onLoginSuccess = { currentScreen = Screen.SmartHome },
                isLoading = authUiState.isLoading,
                error = authUiState.error,
                onErrorDismiss = { authViewModel.clearError() },
            )
            // 登录成功后跳转
            if (authUiState.loginSuccess) {
                authViewModel.resetLoginFlag()
                currentScreen = Screen.SmartHome
            }
        }

        is Screen.Register -> {
            RegisterScreen(
                onRegister = { username, password, email, nickname ->
                    authViewModel.register(username, password, email, nickname)
                },
                onNavigateToLogin = { currentScreen = Screen.Login },
                onRegisterSuccess = { currentScreen = Screen.SmartHome },
                isLoading = authUiState.isLoading,
                error = authUiState.error,
                onErrorDismiss = { authViewModel.clearError() },
            )
            if (authUiState.registerSuccess) {
                authViewModel.resetLoginFlag()
                currentScreen = Screen.SmartHome
            }
        }

        is Screen.Profile -> {
            ProfileScreen(
                userProfile = authUiState.userProfile,
                role = authUiState.role,
                onUpdateProfile = { nickname, email, phone ->
                    authViewModel.updateProfile(nickname, email, phone)
                },
                onLogout = {
                    authViewModel.logout()
                    currentScreen = Screen.SmartHome
                },
                onNavigateToAdmin = { currentScreen = Screen.Admin },
                onBack = { currentScreen = Screen.SmartHome },
                isLoading = authUiState.isLoading,
                error = authUiState.error,
                onErrorDismiss = { authViewModel.clearError() },
            )
        }

        is Screen.Admin -> {
            AdminHomeScreen(
                uiState = adminUiState,
                onLoadUsers = { adminViewModel.loadUsers(it) },
                onUpdateUser = { id, req -> adminViewModel.updateUser(id, req) },
                onDeleteUser = { adminViewModel.deleteUser(it) },
                onLoadAuditLogs = { adminViewModel.loadAuditLogs(it) },
                onBack = { currentScreen = Screen.Profile },
            )
        }

        is Screen.SmartHome -> {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color(0xFFF4F7FB),
            ) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = Color.Transparent,
                ) { innerPadding ->
                    SmartHomeScreen(
                        modifier = Modifier.padding(innerPadding),
                        state = state.value,
                        onConnect = controller::connect,
                        onDisconnect = { controller.disconnect() },
                        onLed1Changed = controller::updateLed1,
                        onAlarmChanged = controller::updateAlarm,
                        onTemperatureChanged = controller::updateTemperature,
                        onHumidityChanged = controller::updateHumidity,
                        onLightChanged = controller::updateLight,
                        onPublish = { controller.publishState() },
                        onQuery = { controller.queryNow() },
                        aiAnalysis = aiAnalysis,
                        isAiLoading = isAiLoading,
                        isCloudMode = isCloudMode,
                        onRefreshAiAnalysis = ::runAiAnalysis,
                        onSwitchAiMode = { isCloudMode = !isCloudMode },
                        chatMessages = chatMessages.value,
                        chatInput = chatInput,
                        onChatInputChanged = { chatInput = it },
                        onChatSend = ::handleChatSend,
                        isChatLoading = isChatLoading,
                        isVoiceAvailable = voiceAvailable,
                        isListening = isListening,
                        partialText = partialText,
                        onMicClick = ::onMicClick,
                        onCancelVoice = ::onCancelVoice,
                        onProfileClick = {
                            if (authUiState.isLoggedIn) {
                                currentScreen = Screen.Profile
                            } else {
                                currentScreen = Screen.Login
                            }
                        },
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun MainActivityPreview() {
    ShiXunTheme {
        SmartHomeApp()
    }
}
