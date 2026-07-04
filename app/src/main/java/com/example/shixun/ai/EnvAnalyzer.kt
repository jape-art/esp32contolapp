package com.example.shixun.ai

import com.example.shixun.model.EnvAnalysis
import com.example.shixun.model.Level
import kotlin.math.roundToInt

/**
 * Local rule-based environmental analysis engine.
 * Evaluates temperature, humidity, and light levels to produce
 * a health score (0–100), multi-dimensional indices, a summary,
 * and actionable suggestions.
 */
object EnvAnalyzer {

    fun analyze(temp: Int, hum: Int, light: Int): EnvAnalysis {
        val tempLevel = evaluateTemperature(temp)
        val humLevel = evaluateHumidity(hum)
        val lightLevel = evaluateLight(light)

        val scores = listOf(
            levelToScore(tempLevel),
            levelToScore(humLevel),
            levelToScore(lightLevel),
        )
        val healthScore = scores.average().toInt().coerceIn(0, 100)

        val suggestions = buildSuggestions(tempLevel, humLevel, lightLevel, temp, hum, light)
        val summary = buildSummary(tempLevel, humLevel, lightLevel, healthScore)

        return EnvAnalysis(
            healthScore = healthScore,
            tempLevel = tempLevel,
            humidityLevel = humLevel,
            lightLevel = lightLevel,
            summary = summary,
            suggestions = suggestions,
        )
    }

    // ─── Multi-dimensional Indices ───────────────────────────────

    /**
     * 体感热指数 (Heat Index / "feels like") — 综合温度与湿度。
     * 公式基于 NOAA 简化模型，仅当 temp >= 27°C 时有意义。
     */
    fun heatIndex(tempC: Int, humPct: Int): Int {
        if (tempC < 27) return tempC
        val t = tempC.toDouble()
        val h = humPct.toDouble()
        val hi = -8.784695 +
            1.61139411 * t +
            2.338549 * h -
            0.14611605 * t * h -
            0.01230809 * t * t -
            0.01642483 * h * h +
            0.002211732 * t * t * h +
            0.00072546 * t * h * h -
            0.000003582 * t * t * h * h
        return hi.roundToInt()
    }

    /**
     * 舒适度指数 — 综合评估人体舒适程度 (0=极不适, 100=完美)。
     */
    fun comfortIndex(tempC: Int, humPct: Int): Int {
        var score = 100

        // 温度扣分
        when {
            tempC < 0 -> score -= 50
            tempC < 10 -> score -= 30
            tempC in 10..15 -> score -= 15
            tempC in 16..28 -> { /* perfect */ }
            tempC in 29..34 -> score -= 10
            tempC in 35..42 -> score -= 25
            else -> score -= 45
        }

        // 湿度扣分
        when {
            humPct < 10 -> score -= 40
            humPct < 20 -> score -= 20
            humPct in 30..60 -> { /* perfect */ }
            humPct in 61..70 -> score -= 10
            humPct in 71..85 -> score -= 20
            humPct in 86..95 -> score -= 30
            else -> score -= 45
        }

        return score.coerceIn(0, 100)
    }

    /** 舒适度文字描述 */
    fun comfortLabel(index: Int): String = when {
        index >= 85 -> "非常舒适"
        index >= 70 -> "舒适"
        index >= 55 -> "一般"
        index >= 40 -> "不适"
        index >= 25 -> "很不适"
        else -> "极不适"
    }

    /**
     * 露点温度 (°C) — 低于 10 干燥、10-16 舒适、16-21 闷热、>21 极闷。
     */
    fun dewPoint(tempC: Int, humPct: Int): Int {
        val t = tempC.toDouble()
        val h = humPct.toDouble()
        if (h <= 0.0) return tempC  // ln(0) = -Infinity, 退化为温度
        val a = 17.27
        val b = 237.7
        val gamma = (a * t) / (b + t) + kotlin.math.ln(h / 100.0)
        val raw = (b * gamma) / (a - gamma)
        return if (raw.isNaN()) tempC else raw.roundToInt()
    }

    /** 霉菌风险 (0=无风险, 100=极高风险) — 露点 > 16 且湿度 > 65% 视为风险区 */
    fun moldRisk(tempC: Int, humPct: Int): Int {
        val dp = dewPoint(tempC, humPct)
        if (dp < 16 || humPct <= 65) return 0
        val risk = ((dp - 16) * 5.0 + (humPct - 65) * 1.5).roundToInt()
        return risk.coerceIn(0, 100)
    }

    /** 光照舒适范围提示 */
    fun lightComfortLabel(light: Int): String = when {
        light < 50 -> "过暗，建议增加照明"
        light in 50..200 -> "偏暗，适合休息"
        light in 201..2000 -> "舒适，适合日常活动"
        light in 2001..3500 -> "明亮，适合工作"
        light in 3501..4000 -> "偏亮，注意防护"
        else -> "过亮，可能刺眼"
    }

    /**
     * 生成供云端 AI 使用的上下文摘要字符串。
     */
    fun contextForCloudAi(temp: Int, hum: Int, light: Int): String {
        val hi = heatIndex(temp, hum)
        val ci = comfortIndex(temp, hum)
        val dp = dewPoint(temp, hum)
        val mr = moldRisk(temp, hum)
        return buildString {
            append("温度 ${temp}°C | 湿度 ${hum}% | 光照 $light\n")
            append("体感温度 ${hi}°C | 舒适指数 $ci/100 (${comfortLabel(ci)})\n")
            append("露点 ${dp}°C | 霉菌风险 $mr/100 | ${lightComfortLabel(light)}\n")
        }
    }

    // ─── Core Grading (unchanged) ────────────────────────────────

    private fun evaluateTemperature(temp: Int): Level = when {
        temp < 0 -> Level.DANGER
        temp < 10 -> Level.WARNING
        temp in 10..15 -> Level.FAIR
        temp in 16..28 -> Level.EXCELLENT
        temp in 29..34 -> Level.GOOD
        temp in 35..42 -> Level.FAIR
        temp in 43..50 -> Level.WARNING
        else -> Level.DANGER
    }

    private fun evaluateHumidity(hum: Int): Level = when {
        hum < 10 -> Level.DANGER
        hum < 20 -> Level.WARNING
        hum in 20..29 -> Level.FAIR
        hum in 30..60 -> Level.EXCELLENT
        hum in 61..70 -> Level.GOOD
        hum in 71..85 -> Level.FAIR
        hum in 86..95 -> Level.WARNING
        else -> Level.DANGER
    }

    private fun evaluateLight(light: Int): Level = when {
        light < 50 -> Level.WARNING
        light in 50..200 -> Level.FAIR
        light in 201..2000 -> Level.EXCELLENT
        light in 2001..3500 -> Level.GOOD
        light in 3501..4000 -> Level.FAIR
        else -> Level.WARNING
    }

    private fun levelToScore(level: Level): Int = when (level) {
        Level.EXCELLENT -> 100
        Level.GOOD -> 80
        Level.FAIR -> 55
        Level.WARNING -> 30
        Level.DANGER -> 10
    }

    private fun buildSummary(
        tempLevel: Level, humLevel: Level, lightLevel: Level, score: Int,
    ): String = buildString {
        when {
            score >= 85 -> append("🏆 环境极佳，")
            score >= 65 -> append("👍 环境良好，")
            score >= 45 -> append("⚠️ 环境一般，")
            score >= 25 -> append("🔔 环境不佳，")
            else -> append("🚨 环境危机，")
        }
        val worst = listOf(tempLevel, humLevel, lightLevel).minByOrNull { levelToScore(it) } ?: tempLevel
        when {
            worst == tempLevel && tempLevel.ordinal >= Level.WARNING.ordinal -> append("温度异常需关注。")
            worst == humLevel && humLevel.ordinal >= Level.WARNING.ordinal -> append("湿度异常需关注。")
            worst == lightLevel && lightLevel.ordinal >= Level.WARNING.ordinal -> append("光照异常需关注。")
            else -> append("各项指标舒适。")
        }
    }

    private fun buildSuggestions(
        tempLevel: Level, humLevel: Level, lightLevel: Level,
        temp: Int, hum: Int, light: Int,
    ): List<String> = buildList {
        when (tempLevel) {
            Level.DANGER -> {
                if (temp < 0) add("❄️ 温度极低（${temp}°C），请开启暖气或检查供暖设备")
                else add("🔥 温度极高（${temp}°C），请开启空调降温或检查设备散热")
            }
            Level.WARNING -> {
                if (temp < 10) add("🥶 温度偏低（${temp}°C），建议增添衣物并适当升温")
                else add("🥵 温度偏高（${temp}°C），建议通风或开启空调")
            }
            Level.FAIR -> {
                if (temp in 10..15) add("🌡️ 温度略低（${temp}°C），可适当调高空调")
                if (temp in 35..42) add("🌡️ 温度略高（${temp}°C），可开启风扇或空调")
            }
            else -> {}
        }
        when (humLevel) {
            Level.DANGER -> {
                if (hum < 10) add("💧 极度干燥（${hum}%），请使用加湿器")
                else add("🌊 极度潮湿（${hum}%），请使用除湿机并注意防霉")
            }
            Level.WARNING -> {
                if (hum < 20) add("🏜️ 空气干燥（${hum}%），建议使用加湿器")
                else add("💦 空气潮湿（${hum}%），建议开启除湿模式")
            }
            Level.FAIR -> {
                if (hum in 20..29) add("🍃 湿度稍低（${hum}%），可适当加湿")
                if (hum in 71..85) add("🍃 湿度稍高（${hum}%），注意通风")
            }
            else -> {}
        }
        when (lightLevel) {
            Level.WARNING -> {
                if (light < 50) add("💡 光照不足（${light}），请开灯或增加照明")
                else add("☀️ 光照过强（${light}），请拉窗帘或调低灯光亮度")
            }
            Level.FAIR -> {
                if (light in 50..200) add("🔅 光照偏弱（${light}），可适当增加亮度")
                if (light in 3501..4000) add("🔅 光照偏强（${light}），可适当调暗")
            }
            else -> {}
        }
        if (isEmpty()) {
            add("✅ 所有环境指标均在舒适范围，无需调整。")
        }
    }
}
