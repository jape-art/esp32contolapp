package com.example.shixun.ai

import com.example.shixun.model.DeviceState
import com.example.shixun.model.EnvAnalysis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object CloudAiService {

    var baseUrl: String = "https://api.openai.com/v1"
    var apiKey: String = ""
    var model: String = "gpt-3.5-turbo"
    var timeoutMs: Int = 15_000
    var enabled: Boolean = false

    // ─── Environmental Analysis ─────────────────────────────────

    suspend fun analyze(state: DeviceState): EnvAnalysis {
        if (!enabled || apiKey.isBlank())
            return EnvAnalyzer.analyze(state.temp, state.hum, state.light)
        return try { callCloudApi(state) }
        catch (_: Exception) { EnvAnalyzer.analyze(state.temp, state.hum, state.light) }
    }

    private suspend fun callCloudApi(state: DeviceState) = withContext(Dispatchers.IO) {
        parseEnhancedResponse(state, sendRequest(buildEnhancedPrompt(state), temperature = 0.7, maxTokens = 800))
    }

    // ─── Pure Conversation Chat ─────────────────────────────────

    /**
     * 纯对话方式：无 JSON 结构化要求，无设备控制。
     * @return AI 的纯文本回复，失败时返回错误提示文本。
     */
    suspend fun chat(
        userMessage: String,
        history: List<Pair<String, String>>,
        deviceContext: String = "",
    ): String {
        if (!enabled || apiKey.isBlank())
            return "AI 未启用，请先配置 API Key。"

        return try {
            callConversationApi(userMessage, history, deviceContext)
        } catch (e: Exception) {
            classifyError(e)
        }
    }

    private suspend fun callConversationApi(
        userMsg: String,
        history: List<Pair<String, String>>,
        deviceContext: String = "",
    ) = withContext(Dispatchers.IO) {
        val response = sendRequest(
            buildConversationPrompt(userMsg, history, deviceContext),
            temperature = 0.7,
            maxTokens = 500,
        )
        extractContent(response)
    }

    private fun buildConversationPrompt(
        userMsg: String,
        history: List<Pair<String, String>>,
        deviceContext: String = "",
    ): String {
        return buildString {
            append("你是一个友好的智能家居助手，可以与用户进行自然、流畅的对话。\n")
            append("你可以回答各种问题，包括智能家居、环境监测、生活建议等。\n")
            append("回复应简洁自然、有人情味，长度控制在 30-100 字。\n\n")

            if (deviceContext.isNotBlank()) {
                append("【当前设备实时状态】\n")
                append(deviceContext)
                append("\n\n")
            }

            if (history.isNotEmpty()) {
                append("【对话历史】\n")
                for ((user, ai) in history.takeLast(6)) {
                    append("用户：$user\n")
                    append("助手：$ai\n")
                }
                append("\n")
            }

            append("【用户消息】$userMsg\n")
        }
    }

    // ─── JSON Utilities ─────────────────────────────────────────

    private fun extractContent(response: String): String {
        return JSONObject(response)
            .getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").getString("content")
            .trim()
    }

    private fun sanitizeAiJson(raw: String): String {
        var s = raw
            .replace(Regex("```json\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("```\\s*"), "")
            .replace("\u201C", "\"").replace("\u201D", "\"")
            .replace("\u2018", "'").replace("\u2019", "'")
            .replace("\uFF1A", ":").replace("\uFF0C", ",")
            .replace(Regex("\"\\s*[D.]\\s*([a-zA-Z])\""), "\": \"$1")
            .replace(Regex("\\b[D.]\\s*([a-zA-Z_]+)(?=\\s*[,}\\n])"), "\": \"$1\"")
            .replace(Regex(",\\s*([}\\]])"), "$1")
            .replace(Regex("^[\"'\\s]+|[\"'\\s]+$"), "")
            .trim()

        val start = s.indexOf('{')
        val end = s.lastIndexOf('}')
        if (start >= 0 && end > start) {
            s = s.substring(start, end + 1)
        }
        return s
    }

    // ─── Error Classification ──────────────────────────────────

    private fun classifyError(e: Exception): String = when {
        e.message?.contains("401", true) == true ->
            "身份验证失败，请检查 API Key 是否正确。"
        e.message?.contains("429", true) == true ->
            "请求过于频繁，请稍后再试。"
        e.message?.contains("timeout", true) == true || e.message?.contains("connect", true) == true ->
            "AI 服务响应超时，请检查网络连接。"
        e.message?.contains("503", true) == true || e.message?.contains("500", true) == true ->
            "AI 服务暂时不可用，请稍后重试。"
        else ->
            "抱歉，暂时无法响应（${e.message?.take(20)}）。"
    }

    // ─── Analysis Prompt ────────────────────────────────────────

    private fun buildEnhancedPrompt(state: DeviceState): String {
        val ctx = EnvAnalyzer.contextForCloudAi(state.temp, state.hum, state.light)
        return buildString {
            append("你是智能家居环境分析专家。\n")
            append("温度${state.temp}°C | 湿度${state.hum}% | 光照${state.light}\n$ctx\n")
            append("Led1:${if(state.led1)"开"else"关"} Body:${if(state.body)"有人"else"无人"}\n\n")
            append("输出纯JSON：{\"healthScore\":80,\"summary\":\"...\",\"subScores\":{...},\"suggestions\":[...6+],\"deviceControl\":{...},\"riskAlerts\":[...]}\n")
        }
    }

    private fun parseEnhancedResponse(state: DeviceState, response: String): EnvAnalysis {
        return try {
            val content = sanitizeAiJson(extractContent(response))
            val ai = JSONObject(content)
            val score = ai.optInt("healthScore", 50).coerceIn(0, 100)
            val sub = ai.optJSONObject("subScores")
            val summary = buildString {
                append(ai.optString("summary", "AI 分析完成"))
                if (sub != null) append(" | 温度${sub.optInt("tempScore",50)} 湿度${sub.optInt("humScore",50)} 光照${sub.optInt("lightScore",50)}")
            }
            val suggestions = ai.optJSONArray("suggestions")?.let { a ->
                (0 until a.length()).map { a.getString(it) }.filter { it.isNotBlank() }
            }?.toMutableList() ?: mutableListOf()
            val dc = ai.optJSONObject("deviceControl")
            if (dc != null) {
                val r = dc.optString("reason", "")
                if (dc.optString("led1Recommend","keep") == "on") suggestions.add("\uD83D\uDCA1 建议开启 Led1：$r")
                if (dc.optString("led1Recommend","keep") == "off") suggestions.add("\uD83D\uDCA1 建议关闭 Led1：$r")
            }
            val risks = ai.optJSONArray("riskAlerts")?.let { a ->
                (0 until a.length()).map { "\u26A0\uFE0F $it" }
            } ?: emptyList()
            val all = buildList { addAll(suggestions); if (risks.isNotEmpty()) { add("【风险预警】"); addAll(risks) } }
            val local = EnvAnalyzer.analyze(state.temp, state.hum, state.light)
            EnvAnalysis(score, local.tempLevel, local.humidityLevel, local.lightLevel,
                summary, all.filter{it.isNotBlank()}.ifEmpty{local.suggestions}, isAICloudResult = true)
        } catch (_: Exception) {
            EnvAnalyzer.analyze(state.temp, state.hum, state.light)
        }
    }

    // ─── HTTP ───────────────────────────────────────────────────

    private fun sendRequest(prompt: String, temperature: Double, maxTokens: Int): String {
        val url = URL("$baseUrl/chat/completions")
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.doOutput = true; conn.doInput = true
            conn.connectTimeout = timeoutMs; conn.readTimeout = timeoutMs
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Authorization", "Bearer $apiKey")
            val body = JSONObject().apply {
                put("model", model)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply { put("role","user"); put("content", prompt) })
                })
                put("temperature", temperature)
                put("max_tokens", maxTokens)
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode != 200) {
                val err = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                throw RuntimeException("API ${conn.responseCode}: $err")
            }
            return conn.inputStream.bufferedReader().readText()
        } finally { conn.disconnect() }
    }
}
