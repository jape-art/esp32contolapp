package com.example.userserver.controller

import com.example.userserver.dto.ApiResponse
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDateTime

@RestController
class HealthController {

    @GetMapping("/api/health")
    fun health(): ResponseEntity<ApiResponse<Map<String, Any>>> {
        val info = mapOf(
            "status" to "UP",
            "time" to LocalDateTime.now().toString(),
            "version" to "1.0.0",
            "service" to "ShiXun User Server",
        )
        return ResponseEntity.ok(ApiResponse.success(info))
    }
}
