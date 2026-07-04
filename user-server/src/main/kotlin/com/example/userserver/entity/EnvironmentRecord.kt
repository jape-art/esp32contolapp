package com.example.userserver.entity

import jakarta.persistence.*
import java.time.LocalDateTime

/**
 * 环境数据记录
 *
 * 字段说明：
 * - 所有 sensor 字段均为 double，缺失维度填 0.0
 * - fields 存储 JSON 数组 ["temperature","humidity","light"]，标记哪些字段来自真实传感器
 * - 缺失维度由报表服务生成模拟值并标记为 "mock"
 */
@Entity
@Table(name = "environment_records", indexes = [
    Index(name = "idx_env_created_at", columnList = "createdAt"),
])
data class EnvironmentRecord(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    /** 温度 (°C) — OneNET identifier: "tem" */
    var temperature: Double = 0.0,

    /** 湿度 (%) — OneNET identifier: "hum" */
    var humidity: Double = 0.0,

    /** 气压 (hPa) — 当前硬件不支持 */
    var pressure: Double = 0.0,

    /** 光照 (lux) — OneNET identifier: "light" */
    var light: Double = 0.0,

    /** 噪声 (dB) — 当前硬件不支持 */
    var noise: Double = 0.0,

    /** PM2.5 (μg/m³) — 当前硬件不支持 */
    var pm25: Double = 0.0,

    /** CO2 (ppm) — 当前硬件不支持 */
    var co2: Double = 0.0,

    /**
     * 真实数据来源标记，JSON 数组
     * 如: ["temperature","humidity","light"]
     * 表示这三个字段来自 OneNET 真实传感器，其余为模拟数据
     */
    @Column(columnDefinition = "TEXT")
    var fields: String = "[]",

    val createdAt: LocalDateTime = LocalDateTime.now(),
)
