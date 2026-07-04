package com.example.shixun.model

data class EnvAnalysis(
    val healthScore: Int,           // 0-100 overall environmental score
    val tempLevel: Level,
    val humidityLevel: Level,
    val lightLevel: Level,
    val summary: String,            // one-line summary
    val suggestions: List<String>,  // actionable suggestions
    val isAICloudResult: Boolean = false,
)

enum class Level(val label: String) {
    EXCELLENT("优"),
    GOOD("良好"),
    FAIR("一般"),
    WARNING("警告"),
    DANGER("危险"),
}