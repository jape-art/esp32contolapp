package com.example.shixun.mqtt

import androidx.compose.runtime.MutableState
import com.example.shixun.model.DeviceState
import com.example.shixun.model.OneNetConfig
import com.example.shixun.user.repository.AppTokenHolder
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * OneNET HTTP API 控制器 — 通过轮询 GET 获取设备属性，通过 POST 设置设备属性。
 */
class OneNetController(
    private val uiScope: CoroutineScope,
    private val deviceState: MutableState<DeviceState>,
    private val showMessage: suspend (String) -> Unit,
) {
    private val ioScope = CoroutineScope(
        SupervisorJob() +
            Dispatchers.IO +
            CoroutineExceptionHandler { _, throwable ->
                safeShowMessage("内部错误：${throwable.message ?: throwable.javaClass.simpleName}")
            }
    )

    @Volatile private var config: OneNetConfig? = null
    private val isPolling = AtomicBoolean(false)
    private var pollJob: Job? = null
    private val isSetting = AtomicBoolean(false)
    private var pollErrorCount = 0
    private var isFirstPollDone = false

    // 用户最近手动修改属性的时间戳，用于防止轮询覆盖用户操作
    private val lastUserActionTime = ConcurrentHashMap<String, Long>()
    companion object {
        private const val USER_ACTION_PROTECT_MS = 9_000L // 用户操作后 9 秒内（覆盖 3 轮询周期）不覆盖
    }

    // ─── 公共 API ───────────────────────────────────────────────────

    fun connect(config: OneNetConfig) {
        val validationError = validateConfig(config)
        if (validationError != null) {
            safeShowMessage(validationError)
            return
        }

        if (isPolling.get()) {
            disconnect(silent = true)
        }

        this.config = config
        pollErrorCount = 0
        isFirstPollDone = false
        lastUserActionTime.clear()
        deviceState.value = deviceState.value.copy(statusText = "启动中...", lastMessage = "正在连接 OneNET API")
        safeShowMessage("正在连接 OneNET 平台...")
        startPolling(config)
    }

    fun disconnect(silent: Boolean = false) {
        stopPolling()
        isFirstPollDone = false
        lastUserActionTime.clear()
        if (!silent) {
            deviceState.value = deviceState.value.copy(
                statusText = "已停止",
                lastMessage = "OneNET 监视已停止",
            )
            safeShowMessage("已断开 OneNET 连接")
        }
    }

    fun queryNow() {
        val currentConfig = config
        if (currentConfig == null) {
            safeShowMessage("请先启动 OneNET 连接")
            return
        }
        if (!isPolling.get()) {
            safeShowMessage("轮询未启动，请先点击「启动」")
            return
        }

        safeShowMessage("正在查询设备属性...")
        ioScope.launch {
            fetchDeviceState(currentConfig, isManual = true)
        }
    }

    /**
     * 发布控制指令 — 通过 POST set-device-property 发送到 OneNET。
     * 仅包含可写属性：Alarm, Led1。
     */
    fun publishState(
        alarm: Boolean = deviceState.value.alarm,
        led1: Boolean = deviceState.value.led1,
    ) {
        val currentConfig = config
        if (currentConfig == null) {
            safeShowMessage("请先启动 OneNET 连接")
            return
        }

        ioScope.launch {
            setDeviceProperties(
                currentConfig,
                alarm = alarm,
                led1 = led1,
            )
        }
    }

    fun updateLed1(led1: Boolean) {
        deviceState.value = deviceState.value.copy(led1 = led1)
        markUserAction("Led1")
        publishState(led1 = led1)
    }

    fun updateAlarm(alarm: Boolean) {
        deviceState.value = deviceState.value.copy(alarm = alarm)
        markUserAction("Alarm")
        publishState(alarm = alarm)
    }

    // Led2~Led4 仅本地持有状态，不提供远程控制入口
    fun updateLed2(led2: Boolean) { deviceState.value = deviceState.value.copy(led2 = led2) }
    fun updateLed3(led3: Boolean) { deviceState.value = deviceState.value.copy(led3 = led3) }
    fun updateLed4(led4: Boolean) { deviceState.value = deviceState.value.copy(led4 = led4) }

    fun updateBody(body: Boolean) {
        deviceState.value = deviceState.value.copy(body = body)
    }

    fun updateHumidity(hum: Int) {
        deviceState.value = deviceState.value.copy(hum = hum.coerceIn(0, 100))
    }

    fun updateTemperature(temp: Int) {
        deviceState.value = deviceState.value.copy(temp = temp.coerceIn(-40, 125))
    }

    fun updateLight(light: Int) {
        deviceState.value = deviceState.value.copy(light = light.coerceIn(0, 4095))
    }

    // ─── 内部实现 ────────────────────────────────────────────────────

    private fun startPolling(config: OneNetConfig) {
        isPolling.set(true)
        pollJob = ioScope.launch {
            fetchDeviceState(config, isManual = false)

            while (isActive && isPolling.get()) {
                delay(config.pollIntervalMs)
                fetchDeviceState(config, isManual = false)
            }
        }
    }

    private fun stopPolling() {
        isPolling.set(false)
        pollJob?.cancel()
        pollJob = null
    }

    private suspend fun fetchDeviceState(
        config: OneNetConfig,
        isManual: Boolean,
    ) = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(config.queryUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Authorization", config.token)
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            if (responseCode != 200) {
                handleHttpError(config, responseCode, connection.errorStream?.bufferedReader()?.readText())
                return@withContext
            }

            val body = connection.inputStream.bufferedReader().readText()
            val json = JSONObject(body)

            val code = json.optInt("code", -1)
            if (code != 0) {
                val msg = json.optString("msg", "未知错误")
                safeShowMessage("查询失败(代码$code): $msg")
                pollErrorCount++
                return@withContext
            }

            val dataArray = json.optJSONArray("data") ?: return@withContext
            parseDeviceProperties(dataArray)

            pollErrorCount = 0
            if (!isFirstPollDone) {
                isFirstPollDone = true
                safeShowMessage("OneNET 连接成功，开始轮询设备属性")
            }
            deviceState.value = deviceState.value.copy(
                statusText = "已连接 OneNET",
            )

            if (isManual) {
                safeShowMessage("查询完成，已更新设备状态")
            }

        } catch (e: Exception) {
            pollErrorCount++
            deviceState.value = deviceState.value.copy(
                statusText = if (pollErrorCount < 3) "轮询异常" else "连接中断",
                lastMessage = "查询失败(${pollErrorCount}次): ${e.message}",
            )
            if (pollErrorCount == 1 || isManual) {
                safeShowMessage("查询失败：${e.message}")
            }
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseDeviceProperties(dataArray: JSONArray) {
        var led1 = deviceState.value.led1
        var led2 = deviceState.value.led2
        var led3 = deviceState.value.led3
        var led4 = deviceState.value.led4
        var alarm = deviceState.value.alarm
        var body = deviceState.value.body
        var temp = deviceState.value.temp
        var hum = deviceState.value.hum
        var light = deviceState.value.light

        val now = System.currentTimeMillis()

        for (i in 0 until dataArray.length()) {
            val item = dataArray.optJSONObject(i) ?: continue
            val identifier = item.optString("identifier", "").trim()
            val rawValue = item.optString("value", "").trim()

            // 跳过用户最近手动修改过的属性（防止轮询覆盖用户操作）
            val lastAction = lastUserActionTime[identifier.lowercase()]
            if (lastAction != null && (now - lastAction) < USER_ACTION_PROTECT_MS) {
                // 用户刚刚操作过这个属性，保留用户的设定值
                when (identifier.lowercase()) {
                    "alarm" -> alarm = deviceState.value.alarm
                    "led1" -> led1 = deviceState.value.led1
            }
                continue
            }

            when (identifier.lowercase()) {
                "alarm" -> alarm = parseBool(rawValue)
                "led1" -> led1 = parseBool(rawValue)
                "led2" -> led2 = parseBool(rawValue)
                "led3" -> led3 = parseBool(rawValue)
                "led4" -> led4 = parseBool(rawValue)
                "body" -> body = parseBool(rawValue)
                "tem" -> parseNumber(rawValue)?.let { temp = it }
                "hum" -> parseNumber(rawValue)?.let { hum = it }
                "light" -> parseNumber(rawValue)?.let { light = it }
                // 未知标识符静默忽略（云平台可能返回额外字段）
            }
        }

        deviceState.value = deviceState.value.copy(
            led1 = led1,
            led2 = led2,
            led3 = led3,
            led4 = led4,
            alarm = alarm,
            body = body,
            temp = temp,
            hum = hum,
            light = light,
            lastMessage = dataArray.toString(),
        )

        // 推送到 user-server（后台数据报表使用）
        ioScope.launch { pushToReportServer(temp, hum, light) }
    }

    /**
     * 解析 bool 值 — 兼容 "true"/"false"/"0"/"1"/"on"/"off" 等格式。
     */
    private fun parseBool(raw: String): Boolean {
        return when (raw.lowercase()) {
            "true", "1", "on" -> true
            else -> false
        }
    }

    /**
     * 解析数值 — 兼容 "40"、"40.5" 等字符串格式，返回 Int。
     */
    private fun parseNumber(raw: String): Int? {
        if (raw.isEmpty()) return null
        // 尝试整数解析
        raw.toIntOrNull()?.let { return it }
        // 尝试浮点数解析后取整
        raw.toDoubleOrNull()?.let { return it.toInt() }
        return null
    }

    /**
     * 记录用户手动修改属性的时间戳（key 统一小写）。
     */
    private fun markUserAction(identifier: String) {
        lastUserActionTime[identifier.lowercase()] = System.currentTimeMillis()
    }

    /**
     * 推送环境数据到 user-server 后台报表服务
     */
    private suspend fun pushToReportServer(temp: Int, hum: Int, light: Int) {
        val token = AppTokenHolder.token
        if (token == null) {
            deviceState.value = deviceState.value.copy(lastMessage = "推送: ❌ 未登录 — 报表数据无法上报")
            return
        }
        val baseUrl = AppTokenHolder.baseUrl

        try {
            val json = org.json.JSONObject().apply {
                put("temperature", temp.toDouble())
                put("humidity", hum.toDouble())
                put("light", light.toDouble())
            }
            val url = URL("${baseUrl.trimEnd('/')}/api/report/push")
            val conn = withContext(Dispatchers.IO) {
                url.openConnection() as HttpURLConnection
            }
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.doOutput = true
            conn.connectTimeout = 5000
            conn.readTimeout = 5000

            conn.outputStream.use { os ->
                os.write(json.toString().toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            if (code != 200) {
                android.util.Log.w("OneNetCtrl", "push report failed: $code")
                deviceState.value = deviceState.value.copy(lastMessage = "推送: ❌ HTTP $code")
            } else {
                deviceState.value = deviceState.value.copy(lastMessage = "推送: ✅ 环境数据已上报 ($temp°C, $hum%, ${light}lux)")
            }
            conn.disconnect()
        } catch (e: Exception) {
            // 推送失败不影响主流程，静默忽略
            android.util.Log.d("OneNetCtrl", "push report: ${e.message}")
        }
    }

    private suspend fun setDeviceProperties(
        config: OneNetConfig,
        alarm: Boolean,
        led1: Boolean,
    ) = withContext(Dispatchers.IO) {
        if (!isSetting.compareAndSet(false, true)) {
            safeShowMessage("正在发送指令，请稍候...")
            return@withContext
        }

        var connection: HttpURLConnection? = null
        try {
            val paramsJson = JSONObject().apply {
                put("Alarm", alarm)
                put("Led1", led1)
            }

            val requestBody = JSONObject().apply {
                put("product_id", config.productId)
                put("device_name", config.deviceName)
                put("params", paramsJson)
            }.toString()

            val url = URL(config.setUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Authorization", config.token)
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }

            connection.outputStream.use { os ->
                os.write(requestBody.toByteArray(Charsets.UTF_8))
            }

            val responseCode = connection.responseCode
            val responseBody = if (responseCode in 200..299) {
                connection.inputStream.bufferedReader().readText()
            } else {
                null
            }

            if (responseBody == null) {
                handleHttpError(config, responseCode, connection.errorStream?.bufferedReader()?.readText())
                return@withContext
            }

            val json = JSONObject(responseBody)
            val code = json.optInt("code", -1)

            if (code == 0) {
                safeShowMessage("控制指令已下达")
                deviceState.value = deviceState.value.copy(lastMessage = requestBody)
            } else {
                val msg = json.optString("msg", "未知错误")
                safeShowMessage("属性设置失败(代码$code): $msg")
            }

        } catch (e: Exception) {
            safeShowMessage("指令发送失败：${e.message}")
        } finally {
            connection?.disconnect()
            isSetting.set(false)
        }
    }

    private fun handleHttpError(config: OneNetConfig, responseCode: Int, errorBody: String?) {
        val message = when (responseCode) {
            401, 403 -> "鉴权失败($responseCode)，请检查 Token 是否有效"
            404 -> "设备不存在($responseCode)，请检查产品 ID 和设备名称"
            else -> "HTTP $responseCode: ${errorBody?.take(100) ?: ""}"
        }
        safeShowMessage(message)
        pollErrorCount++
    }

    // ─── 工具方法 ────────────────────────────────────────────────────

    private fun validateConfig(config: OneNetConfig): String? {
        if (config.token.isBlank()) return "Token 不能为空"
        if (config.productId.isBlank()) return "产品 ID 不能为空"
        if (config.deviceName.isBlank()) return "设备名称不能为空"
        return null
    }

    private fun formatTime(millis: Long): String {
        val sdf = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
        return sdf.format(java.util.Date(millis))
    }

    private fun safeShowMessage(message: String) {
        ioScope.launch(Dispatchers.Main) {
            runCatching { showMessage(message) }.onFailure {
                // UI 层销毁时忽略异常
            }
        }
    }
}
