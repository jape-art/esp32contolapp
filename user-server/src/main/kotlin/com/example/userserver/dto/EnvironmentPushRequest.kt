package com.example.userserver.dto

/** 环境数据推送请求（Android 端上报） */
data class EnvironmentPushRequest(
    val temperature: Double? = null,
    val humidity: Double? = null,
    val pressure: Double? = null,
    val light: Double? = null,
    val noise: Double? = null,
    val pm25: Double? = null,
    val co2: Double? = null,
) {
    /** 返回请求中提供的非空字段列表 */
    fun toFieldList(): List<String> {
        val fields = mutableListOf<String>()
        if (temperature != null) fields.add("temperature")
        if (humidity != null) fields.add("humidity")
        if (pressure != null) fields.add("pressure")
        if (light != null) fields.add("light")
        if (noise != null) fields.add("noise")
        if (pm25 != null) fields.add("pm25")
        if (co2 != null) fields.add("co2")
        return fields
    }
}
