package com.example.userserver.dto

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** 环境数据响应 */
data class EnvironmentResponse(
    val code: Int = 200,
    val message: String = "success",
    val data: EnvDataPayload,
)

data class EnvDataPayload(
    /** 实时监测值 */
    val realtime: RealtimeData,
    /** 历史趋势 (折线图数据) */
    val history: List<HistoryPoint>,
    /** 参数占比 (环图数据) */
    val distribution: List<DistributionItem>,
    /** 对比数据 (柱状图数据) */
    val comparison: List<ComparisonItem>,
    /** 节点状态 */
    val nodes: List<NodeStatus>,
    /** 告警列表 */
    val alerts: List<AlertItem>,
)

data class RealtimeData(
    val temperature: Double = 25.6,
    val humidity: Double = 62.3,
    val pressure: Double = 1013.2,
    val light: Double = 850.0,
    val noise: Double = 45.0,
    val pm25: Double = 35.0,
    val co2: Double = 450.0,
    val updatedAt: String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
    /**
     * 数据来源标记
     * key=字段名, value="onet"(真实传感器) / "mock"(模拟数据)
     * 如: {"temperature":"onet","humidity":"onet","light":"onet","pressure":"mock",...}
     */
    val dataSources: Map<String, String> = emptyMap(),
)

data class HistoryPoint(
    val time: String,
    val temperature: Double,
    val humidity: Double,
    val pressure: Double,
    val dataSources: Map<String, String> = emptyMap(),
)

data class DistributionItem(
    val name: String,
    val value: Double,
)

data class ComparisonItem(
    val period: String,
    val temperature: Double,
    val humidity: Double,
    val pressure: Double,
    val dataSources: Map<String, String> = emptyMap(),
)

data class NodeStatus(
    val id: String,
    val name: String,
    val status: String,    // online / offline / warning
    val battery: Int,
    val lastSeen: String,
)

data class AlertItem(
    val level: String,     // critical / warning / info
    val message: String,
    val timestamp: String,
)
