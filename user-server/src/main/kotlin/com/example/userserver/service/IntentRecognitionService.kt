package com.example.userserver.service

import com.example.userserver.dto.IntentResult
import com.example.userserver.entity.ModelConfig
import com.example.userserver.util.AESUtil
import com.fasterxml.jackson.databind.ObjectMapper
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.springframework.stereotype.Service
import java.util.concurrent.TimeUnit

/**
 * 意图识别服务
 * 调用 LLM 解析用户自然语言指令，识别为结构化控制命令
 */
@Service
class IntentRecognitionService(
    private val modelConfigService: ModelConfigService,
    private val objectMapper: ObjectMapper,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /** 系统提示词 — 指导 LLM 输出格式 */
    private val systemPrompt = """你是一个智能家居控制助手。请解析用户意图，只返回 JSON 格式，不要包含其他文字。

支持的 intent 类型：
1. "control" — 设备控制（如开关灯、调温度等）
2. "query_weather" — 查询天气
3. "chat" — 普通对话

返回格式：
{"intent":"控制类型","device":"设备名","action":"操作","params":{}}

支持的设备类型：
- light: 灯/照明
- air_conditioner: 空调
- fan: 风扇
- curtain: 窗帘
- tv: 电视
- speaker: 音箱
- socket: 插座

支持的操作：
- turnOn/turnOff: 开关
- setTemperature: 设置温度
- setMode: 切换模式
- setSpeed: 设置速度
- setBrightness: 设置亮度

示例：
- "打开客厅灯" → {"intent":"control","device":"light","action":"turnOn","params":{"location":"客厅"}}
- "把空调调到26度" → {"intent":"control","device":"air_conditioner","action":"setTemperature","params":{"temperature":26}}
- "风扇开大点" → {"intent":"control","device":"fan","action":"setSpeed","params":{"speed":"high"}}
- "北京天气怎么样" → {"intent":"query_weather","device":null,"action":null,"params":{"location":"北京"}}
- "你好" → {"intent":"chat","device":null,"action":null,"params":{}}
""".trimIndent()

    /**
     * 识别用户输入的意图
     * @param userInput 用户输入文本
     * @return IntentResult 结构化意图
     */
    fun recognize(userInput: String): IntentResult {
        // 先尝试简单的关键词匹配（快速路径，不调 LLM）
        val keywordResult = keywordMatch(userInput)
        if (keywordResult != null) return keywordResult

        // 无关键词匹配，调用 LLM 识别
        return try {
            llmRecognize(userInput)
        } catch (e: Exception) {
            // LLM 识别失败，回退到普通聊天
            IntentResult(intent = "chat")
        }
    }

    /** 关键词快速匹配 */
    private fun keywordMatch(input: String): IntentResult? {
        val text = input.lowercase().trim()

        // 天气查询
        val weatherKeywords = listOf("天气", "气温", "温度", "下雨", "下雪", "台风", "晴", "雨")
        if (weatherKeywords.any { text.contains(it) }) {
            // 提取地点（省份/城市）
            val location = extractLocation(text)
            if (location.length <= 4 && location.isNotEmpty()) {
                return IntentResult(
                    intent = "query_weather",
                    params = mapOf("location" to location),
                )
            }
            if (text.contains("天气") && location.isEmpty()) {
                return IntentResult(
                    intent = "query_weather",
                    params = emptyMap(),
                )
            }
        }

        // 设备开关控制
        val deviceMap = mapOf(
            "灯" to "light", "照明" to "light", "灯泡" to "light",
            "空调" to "air_conditioner",
            "风扇" to "fan", "电扇" to "fan",
            "窗帘" to "curtain", "帘子" to "curtain",
            "电视" to "tv", "电视机" to "tv",
            "音箱" to "speaker", "音响" to "speaker",
            "插座" to "socket", "电源" to "socket",
        )

        for ((keyword, device) in deviceMap) {
            if (text.contains(keyword)) {
                val action = when {
                    text.contains("开") && !text.contains("关") -> "turnOn"
                    text.contains("关") -> "turnOff"
                    text.contains("打开") -> "turnOn"
                    text.contains("关闭") -> "turnOff"
                    else -> null
                }
                if (action != null) {
                    val location = extractLocation(text)
                    val params = if (location.isNotEmpty()) mapOf("location" to location) else emptyMap()
                    return IntentResult(
                        intent = "control",
                        device = device,
                        action = action,
                        params = params,
                        commandText = "$action:$device${if (location.isNotEmpty()) ":$location" else ""}",
                    )
                }
            }
        }

        return null
    }

    /** 调用 LLM 识别意图 */
    private fun llmRecognize(input: String): IntentResult {
        val config = modelConfigService.findDefaultEntity()
        val apiKey = AESUtil.decrypt(config.apiKeyEncrypted)
        val apiUrl = "${config.apiBaseUrl}/chat/completions"

        val requestBody = mapOf(
            "model" to config.modelId,
            "messages" to listOf(
                mapOf("role" to "system", "content" to systemPrompt),
                mapOf("role" to "user", "content" to input),
            ),
            "temperature" to 0.1,
            "max_tokens" to 200,
            "stream" to false,
        )

        val jsonBody = objectMapper.writeValueAsString(requestBody)
        val httpRequest = Request.Builder()
            .url(apiUrl)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(httpRequest).execute()
        val responseBody = response.body?.string() ?: throw Exception("空响应")

        if (!response.isSuccessful) throw Exception("API 错误: $responseBody")

        val json = objectMapper.readTree(responseBody)
        val content = json.path("choices").path(0).path("message").path("content").asText("{}")

        // 提取 JSON（去除可能的 markdown 代码块包裹）
        val jsonStr = content.trim()
            .removePrefix("```json").removePrefix("```")
            .trim()
            .removeSuffix("```")
            .trim()

        return try {
            objectMapper.readValue(jsonStr, IntentResult::class.java)
        } catch (e: Exception) {
            IntentResult(intent = "chat")
        }
    }

    /** 从文本中提取地点（简单实现，只取常见城市名称） */
    private fun extractLocation(text: String): String {
        val cities = listOf(
            "北京", "上海", "广州", "深圳", "杭州", "成都", "武汉", "南京",
            "重庆", "天津", "苏州", "西安", "长沙", "郑州", "东莞", "青岛",
            "沈阳", "宁波", "昆明", "大连", "厦门", "合肥", "佛山", "福州",
            "哈尔滨", "济南", "温州", "长春", "石家庄", "常州", "泉州", "南宁",
            "贵阳", "南昌", "太原", "烟台", "嘉兴", "南通", "金华", "珠海",
            "惠州", "徐州", "海口", "乌鲁木齐", "绍兴", "中山", "台州", "兰州",
            "四川", "广东", "浙江", "江苏", "山东", "河南", "湖北", "湖南",
        )
        for (city in cities) {
            if (text.contains(city)) return city
        }
        return ""
    }

    /** 将意图结果转换为 MQTT 命令 */
    fun intentToMqttCommand(result: IntentResult): String? {
        if (result.intent != "control" || result.device == null || result.action == null) return null
        val location = result.params["location"] ?: ""
        return if (location.toString().isNotEmpty()) {
            "${result.action}:${result.device}:${location}"
        } else {
            "${result.action}:${result.device}"
        }
    }
}
