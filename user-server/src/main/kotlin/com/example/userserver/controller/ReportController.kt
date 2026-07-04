package com.example.userserver.controller

import com.example.userserver.dto.ApiResponse
import com.example.userserver.dto.EnvDataPayload
import com.example.userserver.dto.EnvironmentPushRequest
import com.example.userserver.service.ReportService
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/report")
class ReportController(
    private val reportService: ReportService,
) {
    /** 获取环境监测数据 */
    @GetMapping("/environment")
    fun getEnvironment(): ResponseEntity<ApiResponse<EnvDataPayload>> {
        val data = reportService.getEnvironmentData()
        return ResponseEntity.ok(ApiResponse.success(data))
    }

    /** 推送环境数据（Android 端上报） */
    @PostMapping("/push")
    fun pushData(
        @AuthenticationPrincipal user: UserDetails,
        @RequestBody request: EnvironmentPushRequest,
    ): ResponseEntity<ApiResponse<Map<String, Any>>> {
        reportService.savePushData(request)
        val count = reportService.getRecordCount()
        return ResponseEntity.ok(ApiResponse.success(mapOf(
            "accepted" to true,
            "totalRecords" to count,
            "lastFields" to request.toFieldList(),
        ), "数据已接收"))
    }

    /** 数据管道诊断（公开） */
    @GetMapping("/status")
    fun getStatus(): ResponseEntity<ApiResponse<Map<String, Any>>> {
        val status = reportService.getPipelineStatus()
        return ResponseEntity.ok(ApiResponse.success(status))
    }

    /**
     * 手动推送测试数据（公开，用于诊断）
     * 用 curl 或浏览器测试：
     *   POST /api/report/test-push
     *   Content-Type: application/json
     *   {"temperature": 26.5, "humidity": 60.0, "light": 300.0}
     */
    @PostMapping("/test-push")
    fun testPush(@RequestBody request: EnvironmentPushRequest): ResponseEntity<ApiResponse<Map<String, Any>>> {
        reportService.savePushData(request)
        val count = reportService.getRecordCount()
        val status = reportService.getPipelineStatus()
        return ResponseEntity.ok(ApiResponse.success(mapOf(
            "accepted" to true,
            "totalRecords" to count,
            "receivedFields" to request.toFieldList(),
            "pipeline" to status,
        ), "手动测试数据已接收"))
    }

    /** 导出 CSV */
    @GetMapping("/export/csv")
    fun exportCsv(): ResponseEntity<ByteArray> {
        val csv = reportService.exportCsv()
        val bytes = csv.toByteArray(Charsets.UTF_8)
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=environment_report.csv")
            .contentType(MediaType.parseMediaType("text/csv; charset=utf-8"))
            .body(bytes)
    }

    /** 导出 HTML 报告（可浏览器打印另存为 PDF） */
    @GetMapping("/export/pdf")
    fun exportPdf(): ResponseEntity<String> {
        val html = reportService.getReportHtml()
        return ResponseEntity.ok()
            .contentType(MediaType.TEXT_HTML)
            .body(html)
    }
}
