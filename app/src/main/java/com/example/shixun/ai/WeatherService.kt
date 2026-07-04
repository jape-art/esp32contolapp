package com.example.shixun.ai

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * 天气查询服务。
 *
 * 基于 xxapi.cn 免费天气 API，
 * 提供指定地点的实时天气查询，含缓存和超时处理。
 *
 * ## 使用方式
 * ```kotlin
 * val result = WeatherService.queryWeather("绵阳")
 * ```
 *
 * ## 配置 API Key
 * 访问 https://xxapi.cn 注册并获取 Key，然后在 Application 中设置：
 * ```kotlin
 * WeatherService.apiKey = "your_key_here"
 * ```
 */
object WeatherService {

    private const val TAG = "WeatherService"

    /** API 基础地址 */
    private const val API_BASE = "https://v2.xxapi.cn/api/weatherDetails"

    /** 默认超时（毫秒） */
    private const val TIMEOUT_MS = 3000

    /** 缓存有效期（毫秒）— 5 分钟 */
    private const val CACHE_TTL_MS = 5 * 60 * 1000L

    // ─── 可配置凭证 ────────────────────────────────────────
    /** API Key（从 https://xxapi.cn 控制面板获取） */
    var apiKey: String = ""
        private set

    /**
     * 设置 API Key。
     * 建议在 Application.onCreate 中调用。
     */
    fun configure(key: String) {
        apiKey = key
    }

    // ─── 数据模型 ─────────────────────────────────────────

    /** 天气查询结果 */
    data class WeatherResult(
        val place: String,           // 城市，如 "山东蓬莱"
        val temperature: Double,     // 温度（摄氏度）
        val weather: String,         // 天气状况，如 "晴"、"小雨"
        val humidity: Int,           // 湿度百分比
        val windDirection: String,   // 风向，如 "东北风"
        val windSpeed: Double,       // 风速（米/秒）
        val windScale: String,       // 风力描述（由风速推导）
        val precipitation: String,   // 降水量，如 "0.8mm"
        val pressure: String,        // 气压，如 "1011.2hPa"
        val highTemp: Int,           // 当日最高温
        val lowTemp: Int,            // 当日最低温
        val description: String,     // 天气描述，如 "持续性的小雨天气。"
        val rawJson: String,         // 原始 JSON（调试用）
    ) {
        /**
         * 将天气数据转换为适合文本显示的自然语言描述。
         */
        fun toDisplayText(): String {
            return buildString {
                append("🌤 $place 天气预报\n\n")
                append("天气：$weather\n")
                append("温度：${lowTemp}~${highTemp}°C\n")
                append("湿度：${humidity}%\n")
                append("风向：${windDirection}，${windScale}（${windSpeed}km/h）\n")
                if (precipitation.isNotBlank() && precipitation != "0.0mm") {
                    append("降水量：$precipitation\n")
                }
                if (pressure.isNotBlank()) {
                    append("气压：$pressure hPa\n")
                }
            }
        }

        /**
         * 生成适合 TTS 语音播报的简短文本。
         */
        fun toSpeechText(): String {
            return buildString {
                append("$place 今天$weather，")
                append("温度${lowTemp}到${highTemp}度，")
                append("${windDirection}，${windScale}，")
                append("湿度百分之$humidity。")
            }
        }
    }

    // ─── 缓存 ─────────────────────────────────────────────
    private data class CacheEntry(
        val result: WeatherResult,
        val timestamp: Long,
    )

    private val cache = mutableMapOf<String, CacheEntry>()

    /**
     * 查询指定地点的天气。
     *
     * @param location 城市名称，如 "北京"、"绵阳"、"上海"
     * @return [WeatherResult] 天气数据
     * @throws WeatherException 查询失败时抛出
     */
    suspend fun queryWeather(location: String): WeatherResult {
        // ── 缓存命中检查 ──
        cache[location]?.let { entry ->
            if (System.currentTimeMillis() - entry.timestamp < CACHE_TTL_MS) {
                Log.d(TAG, "缓存命中: $location")
                return entry.result
            }
        }

        Log.d(TAG, "发起天气查询: city=$location")
        val result = withContext(Dispatchers.IO) {
            executeQuery(location)
        }

        // 存入缓存
        cache[location] = CacheEntry(result, System.currentTimeMillis())
        return result
    }

    /**
     * 清除缓存（强制下次查询重新请求 API）。
     */
    fun clearCache() {
        cache.clear()
    }

    // ─── HTTP ─────────────────────────────────────────────

    /**
     * @throws WeatherException 网络异常或 API 返回错误时抛出
     */
    private fun executeQuery(location: String): WeatherResult {
        if (apiKey.isBlank()) {
            throw WeatherException("API Key 未配置，请在 https://xxapi.cn 注册获取")
        }

        val urlStr = "$API_BASE?city=${URLEncoder.encode(location, "UTF-8")}"

        val conn = URL(urlStr).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "GET"
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.doInput = true
            conn.setRequestProperty("Authorization", "Bearer $apiKey")

            val responseCode = conn.responseCode
            if (responseCode != 200) {
                val err = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                throw WeatherException("HTTP $responseCode: ${err.take(100)}")
            }

            val jsonStr = conn.inputStream.bufferedReader().readText()
            return parseResponse(jsonStr)
        } catch (e: WeatherException) {
            throw e
        } catch (e: Exception) {
            throw WeatherException("网络请求失败: ${e.message?.take(60)}", e)
        } finally {
            conn.disconnect()
        }
    }

    // ─── JSON 解析 ────────────────────────────────────────

    private fun parseResponse(jsonStr: String): WeatherResult {
        val root = JSONObject(jsonStr)

        val code = root.optInt("code", -1)
        if (code != 200) {
            val msg = root.optString("msg", "未知错误")
            throw WeatherException("API 返回错误 (code=$code): $msg")
        }

        val data = root.optJSONObject("data")
            ?: throw WeatherException("天气数据异常：缺少 data 字段")

        // ── 城市名称 ──
        val cityObj = data.optJSONObject("city")
        val place: String = if (cityObj != null) {
            val province = cityObj.optString("Adm1NameZH", "")
            val cityName = cityObj.optString("LocationNameZH", "未知地点")
            if (province.isNotBlank()) "$province $cityName" else cityName
        } else {
            data.optString("city", "未知地点")
        }

        // ── 逐日预报数组 ──
        val dailyArray = data.optJSONArray("data")
        if (dailyArray == null || dailyArray.length() == 0) {
            throw WeatherException("天气数据异常：缺少逐日预报数据")
        }

        // 取当天（第一条）数据
        val today = dailyArray.getJSONObject(0)

        val highTemp = today.optInt("tempMax", 0)
        val lowTemp = today.optInt("tempMin", 0)

        // 字段都是字符串，需转换
        val temperature = today.optString("tempMax", "0").toDoubleOrNull() ?: 0.0
        val weather = today.optString("textDay", "未知")
        val humidity = today.optString("humidity", "0").toIntOrNull() ?: 0
        val windDirection = today.optString("windDirDay", "未知")
        val windSpeedStr = today.optString("windSpeedDay", "0")
        val windSpeed = windSpeedStr.toDoubleOrNull() ?: 0.0
        val windScale = today.optString("windScaleDay", "未知")
        val precipitation = today.optString("precip", "0.0") + "mm"
        val pressure = today.optString("pressure", "")
        val description = ""

        return WeatherResult(
            place = place,
            temperature = temperature,
            weather = weather,
            humidity = humidity,
            windDirection = windDirection,
            windSpeed = windSpeed,
            windScale = windScale,
            precipitation = precipitation,
            pressure = pressure,
            highTemp = highTemp,
            lowTemp = lowTemp,
            description = description,
            rawJson = jsonStr,
        )
    }

    // ─── 异常 ─────────────────────────────────────────────

    class WeatherException(message: String, cause: Throwable? = null) :
        Exception(message, cause)
}
