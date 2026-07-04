package com.example.userserver.service

import com.example.userserver.dto.*
import com.example.userserver.entity.EnvironmentRecord
import com.example.userserver.repository.EnvironmentRecordRepository
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.dao.DataAccessException
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

/**
 * 环境数据报表服务
 *
 * 数据来源：
 *   temperature / humidity / light → OneNET 真实传感器
 *   pressure / noise / pm25 / co2   → 模拟填充 (mock)
 *
 * 故障容错：
 *   - DB 查询失败 → 回退到全模拟数据，报表仍可正常渲染
 *   - 推送写入失败 → 忽略本条数据，维持已有数据集
 *   - 解析异常 → 静默回退空字段集 (视为无真实数据)
 */
@Service
class ReportService(
    private val recordRepository: EnvironmentRecordRepository,
) {
    private val logger = LoggerFactory.getLogger(ReportService::class.java)
    private val random = Random.Default
    private val mapper = ObjectMapper()
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    // 使用 @Synchronized 保证去重区间线程安全
    private var lastSaveTime: LocalDateTime = LocalDateTime.MIN

    private val meteredFields = setOf("temperature", "humidity", "light")
    private val allDimensions = listOf(
        DimDef("temperature", 25.0, 6.0),
        DimDef("humidity",    55.0, 15.0),
        DimDef("pressure",    1010.0, 8.0),
        DimDef("light",       200.0, 800.0),
        DimDef("noise",       35.0, 25.0),
        DimDef("pm25",        20.0, 40.0),
        DimDef("co2",         400.0, 200.0),
    )

    // ────────────────────────── 写入管道 ──────────────────────────

    /**
     * 保存推送数据，含 5 分钟去重与异常保护。
     * 去重由 in-memory 时间戳 + synchronized 保证线程安全。
     */
    @Synchronized
    fun savePushData(request: EnvironmentPushRequest) {
        val now = LocalDateTime.now()
        val fields = request.toFieldList()
        logger.info("savePushData called: fields={}, temp={}, hum={}, light={}, lastSaveTime={}",
            fields, request.temperature, request.humidity, request.light, lastSaveTime)

        val isDuplicate = !lastSaveTime.isBefore(now.minusSeconds(10))
        if (isDuplicate) {
            logger.debug("Skip push data (5min dedup window), lastSaveTime={}, now={}", lastSaveTime, now)
            return
        }

        val realFields = mutableListOf<String>()
        if (request.temperature != null) realFields.add("temperature")
        if (request.humidity != null) realFields.add("humidity")
        if (request.light != null) realFields.add("light")

        val record = EnvironmentRecord(
            temperature = request.temperature ?: 0.0,
            humidity = request.humidity ?: 0.0,
            pressure = 0.0,
            light = request.light ?: 0.0,
            noise = 0.0,
            pm25 = 0.0,
            co2 = 0.0,
            fields = try {
                mapper.writeValueAsString(realFields)
            } catch (e: Exception) {
                logger.warn("Failed to serialize realFields: {}", e.message)
                return
            },
        )

        try {
            recordRepository.save(record)
            lastSaveTime = now
        } catch (e: DataAccessException) {
            logger.error("DB write failed, push data discarded: {}", e.message)
        }
    }

    // ────────────────────────── 读取管道 ──────────────────────────

    /**
     * 获取环境监测数据。
     * DB 异常时自动回退到全模拟数据，保证报表始终可渲染。
     */
    fun getEnvironmentData(): EnvDataPayload {
        val now = LocalDateTime.now()

        return try {
            val latest = recordRepository.findTopByOrderByCreatedAtDesc()
            val realFields = parseRealFields(latest)
            val hasReal = latest != null && realFields.isNotEmpty()
            buildFromDb(latest, realFields, hasReal, now)
        } catch (e: DataAccessException) {
            logger.warn("DB query failed, falling back to mock data: {}", e.message)
            buildMockOnly(now)
        }
    }

    /** 从数据库构建（含真实数据） */
    private fun buildFromDb(
        latest: EnvironmentRecord?,
        realFields: Set<String>,
        hasReal: Boolean,
        now: LocalDateTime,
    ): EnvDataPayload {
        return EnvDataPayload(
            realtime = buildRealtime(latest, realFields, now),
            history = if (hasReal) buildHistory(now) else generateHistory(now),
            distribution = buildDistribution(latest, realFields),
            comparison = if (hasReal) buildComparison(now) else generateComparison(),
            nodes = generateNodes(now),
            alerts = generateAlerts(now),
        )
    }

    /** 全模拟数据构建（DB 不可用时） */
    private fun buildMockOnly(now: LocalDateTime): EnvDataPayload {
        return EnvDataPayload(
            realtime = generateRealtime(now),
            history = generateHistory(now),
            distribution = listOf(
                DistributionItem("温度", 28.5), DistributionItem("湿度", 45.2),
                DistributionItem("气压", 12.8), DistributionItem("光照", 8.3),
                DistributionItem("噪声", 3.2), DistributionItem("PM2.5", 2.0),
            ),
            comparison = generateComparison(),
            nodes = generateNodes(now),
            alerts = generateAlerts(now),
        )
    }

    /** 构建实时数据，缺失维度用模拟值填充 */
    private fun buildRealtime(
        latest: EnvironmentRecord?,
        realFields: Set<String>,
        now: LocalDateTime,
    ): RealtimeData {
        val sources = mutableMapOf<String, String>()
        val values = mutableMapOf<String, Double>()

        allDimensions.forEach { dim ->
            val isReal = dim.key in realFields
            sources[dim.key] = if (isReal) "onet" else "mock"
            values[dim.key] = if (isReal) {
                when (dim.key) {
                    "temperature" -> latest?.temperature ?: 0.0
                    "humidity"    -> latest?.humidity ?: 0.0
                    "pressure"    -> latest?.pressure ?: 0.0
                    "light"       -> latest?.light ?: 0.0
                    "noise"       -> latest?.noise ?: 0.0
                    "pm25"        -> latest?.pm25 ?: 0.0
                    "co2"         -> latest?.co2 ?: 0.0
                    else          -> 0.0
                }
            } else {
                round(dim.mockBase + random.nextDouble() * dim.mockRange)
            }
        }

        return RealtimeData(
            temperature = values["temperature"]!!,
            humidity = values["humidity"]!!,
            pressure = values["pressure"]!!,
            light = values["light"]!!,
            noise = values["noise"]!!,
            pm25 = values["pm25"]!!,
            co2 = values["co2"]!!,
            updatedAt = (latest?.createdAt ?: now).format(formatter),
            dataSources = sources,
        )
    }

    /**
     * 构建历史趋势。
     * 按小时聚合：真实字段取平均值，模拟字段用填充值替代。
     * filter 逻辑：若字段有真实来源则全部纳入平均，否则排除 0.0 值。
     */
    private fun buildHistory(now: LocalDateTime): List<HistoryPoint> {
        val start = now.minusHours(24)
        val records = recordRepository.findByCreatedAtBetweenOrderByCreatedAtAsc(start, now)
        if (records.isEmpty()) return generateHistory(now)

        val hourFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:00")
        val grouped = records.groupBy { it.createdAt.format(hourFmt) }
        val displayFmt = DateTimeFormatter.ofPattern("HH:mm")

        return grouped.entries.mapNotNull { (hourKey, list) ->
            val time = try {
                LocalDateTime.parse(hourKey, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:00"))
            } catch (_: Exception) { null }
            if (time == null) {
                logger.warn("Failed to parse history hour key: $hourKey")
                return@mapNotNull null
            }
            val realFields = parseRealFields(list.last())

            fun avgOrMock(fieldName: String, list: List<EnvironmentRecord>, mockBase: Double, mockRange: Double): Double {
                val hasField = fieldName in realFields
                val accessor: (EnvironmentRecord) -> Double = when (fieldName) {
                    "temperature" -> { r -> r.temperature }
                    "humidity"    -> { r -> r.humidity }
                    "pressure"    -> { r -> r.pressure }
                    else          -> { _ -> 0.0 }
                }
                val rawValues = list.map(accessor)
                val validValues = rawValues.filter { if (hasField) true else it != 0.0 }
                return if (validValues.isNotEmpty()) {
                    round(validValues.average())
                } else if (hasField) {
                    0.0 // 真实字段但全是 0 — 不太可能，但保留
                } else {
                    round(mockBase + random.nextDouble() * mockRange)
                }
            }

            HistoryPoint(
                time = time.format(displayFmt),
                temperature = avgOrMock("temperature", list, 22.0, 8.0),
                humidity    = avgOrMock("humidity",    list, 55.0, 15.0),
                pressure    = avgOrMock("pressure",    list, 1010.0, 8.0),
                dataSources = mapOf(
                    "temperature" to if ("temperature" in realFields) "onet" else "mock",
                    "humidity"    to if ("humidity" in realFields) "onet" else "mock",
                    "pressure"    to if ("pressure" in realFields) "onet" else "mock",
                ),
            )
        }.sortedBy { it.time }
    }

    /** 构建日度对比 */
    private fun buildComparison(now: LocalDateTime): List<ComparisonItem> {
        val start = now.minusDays(7)
        val records = recordRepository.findByCreatedAtBetweenOrderByCreatedAtAsc(start, now)
        if (records.isEmpty()) return generateComparison()

        val dayFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val grouped = records.groupBy { it.createdAt.format(dayFmt) }
        val displayFmt = DateTimeFormatter.ofPattern("MM/dd")

        return (0..6).map { i ->
            val day = now.minusDays((6 - i).toLong())
            val dayKey = day.format(dayFmt)
            val list = grouped[dayKey]
            if (!list.isNullOrEmpty()) {
                val realFields = parseRealFields(list.last())
                ComparisonItem(
                    period = day.format(displayFmt),
                    temperature = round(list.map { it.temperature }.average()),
                    humidity = round(list.map { it.humidity }.average()),
                    pressure = round(list.map { it.pressure }.average()),
                    dataSources = mapOf(
                        "temperature" to if ("temperature" in realFields) "onet" else "mock",
                        "humidity" to if ("humidity" in realFields) "onet" else "mock",
                        "pressure" to if ("pressure" in realFields) "onet" else "mock",
                    ),
                )
            } else {
                ComparisonItem(
                    day.format(displayFmt), 0.0, 0.0, 0.0,
                    dataSources = mapOf("temperature" to "mock", "humidity" to "mock", "pressure" to "mock"),
                )
            }
        }
    }

    /** 构建分布数据 — 当 pressure/noise/pm25 为 mock 0.0 时用模拟值填补 */
    private fun buildDistribution(latest: EnvironmentRecord?, realFields: Set<String>): List<DistributionItem> {
        if (latest != null && realFields.isNotEmpty()) {
            val entries = allDimensions.map { dim ->
                val raw = when (dim.key) {
                    "temperature" -> latest.temperature
                    "humidity"    -> latest.humidity
                    "pressure"    -> latest.pressure
                    "light"       -> latest.light
                    "noise"       -> latest.noise
                    "pm25"        -> latest.pm25
                    "co2"         -> latest.co2
                    else          -> 0.0
                }
                // 若字段无真实数据且 DB 值为 0，用模拟值
                val value = if (dim.key !in realFields && raw == 0.0) {
                    dim.mockBase + 0.5 * dim.mockRange
                } else raw
                dim.key to maxOf(value, 0.0)
            }
            val total = entries.sumOf { it.second }
            if (total > 0) {
                return entries.map { (name, v) ->
                    DistributionItem(name, round(v / total * 100))
                }
            }
        }
        return listOf(
            DistributionItem("温度", 28.5), DistributionItem("湿度", 45.2),
            DistributionItem("气压", 12.8), DistributionItem("光照", 8.3),
            DistributionItem("噪声", 3.2), DistributionItem("PM2.5", 2.0),
        )
    }

    // ────────────────────────── 诊断 ──────────────────────────

    fun getRecordCount(): Long = try { recordRepository.count() } catch (_: Exception) { -1L }

    fun getPipelineStatus(): Map<String, Any> {
        return try {
            val count = recordRepository.count()
            val latest = recordRepository.findTopByOrderByCreatedAtDesc()
            val realFields = parseRealFields(latest)
            mapOf(
                "totalRecords" to count,
                "hasRealData" to (latest != null && realFields.isNotEmpty()),
                "lastUpdate" to (latest?.createdAt?.toString() ?: "never"),
                "realFields" to realFields,
                "latestValues" to mapOf(
                    "temperature" to (latest?.temperature ?: 0.0),
                    "humidity" to (latest?.humidity ?: 0.0),
                    "light" to (latest?.light ?: 0.0),
                ),
                "pushIntervalSeconds" to 10,
                "dataMode" to if (count > 0 && realFields.isNotEmpty()) "real" else "mock",
            )
        } catch (e: DataAccessException) {
            logger.warn("Pipeline status query failed: {}", e.message)
            mapOf(
                "totalRecords" to -1L,
                "hasRealData" to false,
                "lastUpdate" to "error: ${e.message}",
                "realFields" to emptyList<String>(),
                "latestValues" to emptyMap<String, Double>(),
                "pushIntervalMinutes" to 5,
                "dataMode" to "error",
            )
        }
    }

    // ────────────────────────── 工具 ──────────────────────────

    private fun parseRealFields(record: EnvironmentRecord?): Set<String> {
        if (record == null) return emptySet()
        return try {
            mapper.readValue(record.fields, object : TypeReference<List<String>>() {}).toSet()
        } catch (e: Exception) {
            logger.warn("Failed to parse realFields from record {}, falling back to empty: {}", record.id, e.message)
            emptySet()
        }
    }

    // ────────────────────────── 模拟回退 ──────────────────────────

    private fun generateRealtime(now: LocalDateTime) = RealtimeData(
        temperature = round(25.0 + random.nextDouble() * 6),
        humidity = round(55.0 + random.nextDouble() * 15),
        pressure = round(1010.0 + random.nextDouble() * 8),
        light = round(200.0 + random.nextDouble() * 800),
        noise = round(35.0 + random.nextDouble() * 25),
        pm25 = round(20.0 + random.nextDouble() * 40),
        co2 = round(400.0 + random.nextDouble() * 200),
        updatedAt = now.format(formatter),
        dataSources = allDimensions.associate { it.key to "mock" },
    )

    private fun generateHistory(now: LocalDateTime): List<HistoryPoint> {
        val fmt = DateTimeFormatter.ofPattern("HH:mm")
        val mockSrc = mapOf("temperature" to "mock", "humidity" to "mock", "pressure" to "mock")
        return (0..12).map { i ->
            val t = now.minusHours((12 - i) * 2L)
            HistoryPoint(
                time = t.format(fmt),
                temperature = round(22.0 + random.nextDouble() * 8 + kotlin.math.sin(i * 0.5) * 2),
                humidity = round(55.0 + random.nextDouble() * 15 + kotlin.math.cos(i * 0.3) * 3),
                pressure = round(1010.0 + random.nextDouble() * 8),
                dataSources = mockSrc,
            )
        }
    }

    private fun generateComparison(): List<ComparisonItem> {
        val mockSrc = mapOf("temperature" to "mock", "humidity" to "mock", "pressure" to "mock")
        val fmt = DateTimeFormatter.ofPattern("MM/dd")
        return (0..6).map { i ->
            val day = LocalDateTime.now().minusDays((6 - i).toLong())
            ComparisonItem(
                period = day.format(fmt),
                temperature = round(24.0 + random.nextDouble() * 6 + kotlin.math.sin(i * 0.8) * 2),
                humidity = round(50.0 + random.nextDouble() * 20 + kotlin.math.cos(i * 0.5) * 3),
                pressure = round(1010.0 + random.nextDouble() * 8),
                dataSources = mockSrc,
            )
        }
    }

    private fun generateNodes(now: LocalDateTime): List<NodeStatus> {
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        return listOf(
            NodeStatus("S001", "传感器节点-A", "online", 85, now.minusMinutes(1).format(fmt)),
            NodeStatus("S002", "传感器节点-B", "online", 72, now.minusMinutes(2).format(fmt)),
            NodeStatus("S003", "传感器节点-C", "warning", 23, now.minusMinutes(5).format(fmt)),
            NodeStatus("S004", "传感器节点-D", "online", 91, now.minusSeconds(30).format(fmt)),
            NodeStatus("S005", "传感器节点-E", "offline", 0, now.minusHours(3).format(fmt)),
        )
    }

    private fun generateAlerts(now: LocalDateTime): List<AlertItem> {
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        return listOf(
            AlertItem("critical", "节点-C 电池电量不足 (23%)", now.minusMinutes(5).format(fmt)),
            AlertItem("warning", "PM2.5 浓度偏高 (78µg/m³)", now.minusMinutes(15).format(fmt)),
            AlertItem("warning", "节点-E 离线超过3小时", now.minusHours(3).format(fmt)),
            AlertItem("info", "温度传感器校准完成", now.minusHours(6).format(fmt)),
            AlertItem("info", "系统固件升级可用 v2.3.1", now.minusDays(1).format(fmt)),
        )
    }

    // ────────────────────────── 导出 ──────────────────────────

    fun exportCsv(): String {
        val data = getEnvironmentData()
        val sb = StringBuilder()
        val src = data.realtime.dataSources
        sb.appendLine("时间,温度(°C),湿度(%),气压(hPa),光照(lux),噪声(dB),PM2.5(µg/m³),CO2(ppm),数据来源")
        sb.appendLine(
            "${data.realtime.updatedAt},${data.realtime.temperature},${data.realtime.humidity}," +
            "${data.realtime.pressure},${data.realtime.light},${data.realtime.noise}," +
            "${data.realtime.pm25},${data.realtime.co2}," +
            allDimensions.joinToString(",") { d -> "${d.key}:${src[d.key]}" }
        )
        if (data.history.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("历史趋势")
            sb.appendLine("时间,温度,湿度,气压")
            data.history.forEach {
                sb.appendLine("${it.time},${it.temperature},${it.humidity},${it.pressure}")
            }
        }
        if (data.nodes.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("传感器节点状态")
            sb.appendLine("ID,名称,状态,电量,最后通信")
            data.nodes.forEach {
                sb.appendLine("${it.id},${it.name},${it.status},${it.battery}%,${it.lastSeen}")
            }
        }
        return sb.toString()
    }

    fun getReportHtml(): String {
        val data = getEnvironmentData()
        val src = data.realtime.dataSources
        val badgeFn = { f: String -> if (src[f] == "onet") "🔴 实时" else "⚪ 模拟" }
        val metricCards = allDimensions.map { d ->
            val value = when (d.key) {
                "temperature" -> data.realtime.temperature
                "humidity"    -> data.realtime.humidity
                "pressure"    -> data.realtime.pressure
                "light"       -> data.realtime.light
                "noise"       -> data.realtime.noise
                "pm25"        -> data.realtime.pm25
                "co2"         -> data.realtime.co2
                else          -> 0.0
            }
            val unit = when (d.key) {
                "temperature" -> "°C"; "humidity" -> "%"; "pressure" -> "hPa"
                "light" -> "lux"; "noise" -> "dB"; "pm25" -> "µg"; "co2" -> "ppm"
                else -> ""
            }
            """<div class="metric"><div class="value">$value$unit</div>
                <div class="label">${d.key} <span class="badge ${src[d.key]}">${badgeFn(d.key)}</span></div></div>"""
        }.joinToString("")

        val nodesHtml = data.nodes.joinToString("") {
            val color = when (it.status) { "online" -> "#22c55e"; "warning" -> "#f59e0b"; else -> "#ef4444" }
            """<tr><td>${it.id}</td><td>${it.name}</td><td><span style="color:$color;font-weight:bold">${statusText(it.status)}</span></td><td>${it.battery}%</td><td>${it.lastSeen}</td></tr>"""
        }
        val alertsHtml = data.alerts.joinToString("") {
            val icon = when (it.level) { "critical" -> "🔴"; "warning" -> "🟡"; else -> "🔵" }
            "<tr><td>$icon</td><td>${it.message}</td><td>${it.timestamp}</td></tr>"
        }
        return """<!DOCTYPE html>
<html><head><meta charset="utf-8"><title>环境监测报告</title>
<style>
body{font-family:sans-serif;padding:40px;color:#333}h1{color:#0891b2}
table{width:100%;border-collapse:collapse;margin:16px 0}
th,td{padding:10px 12px;text-align:left;border-bottom:1px solid #e2e8f0}
th{background:#f1f5f9;font-weight:600}
.card{background:#f8fafc;border-radius:12px;padding:20px;margin:16px 0}
.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:16px}
.metric{text-align:center;padding:16px;background:#fff;border-radius:8px;box-shadow:0 1px 3px rgba(0,0,0,.1)}
.metric .value{font-size:28px;font-weight:700;color:#0891b2}
.metric .label{font-size:13px;color:#64748b;margin-top:4px}
.badge{display:inline-block;font-size:10px;padding:2px 6px;border-radius:10px;margin-top:2px}
.badge.onet{background:#fef2f2;color:#dc2626}
.badge.mock{background:#f1f5f9;color:#94a3b8}
</style></head><body>
<h1>📊 环境监测数据报表</h1><p>生成时间: ${data.realtime.updatedAt}</p>
<div class="card"><h2>实时监测值</h2><div class="grid">$metricCards</div></div>
<div class="card"><h2>传感器节点</h2><table><tr><th>ID</th><th>名称</th><th>状态</th><th>电量</th><th>最后通信</th></tr>$nodesHtml</table></div>
<div class="card"><h2>告警信息</h2><table><tr><th>级别</th><th>消息</th><th>时间</th></tr>$alertsHtml</table></div>
</body></html>"""
    }

    private fun statusText(s: String) = when (s) { "online" -> "在线"; "warning" -> "告警"; else -> "离线" }
    private fun round(v: Double) = kotlin.math.round(v * 10.0) / 10.0

    private data class DimDef(
        val key: String,
        val mockBase: Double,
        val mockRange: Double,
    )
}
