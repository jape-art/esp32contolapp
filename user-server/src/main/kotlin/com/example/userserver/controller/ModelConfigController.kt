package com.example.userserver.controller

import com.example.userserver.dto.ApiResponse
import com.example.userserver.dto.ModelConfigRequest
import com.example.userserver.dto.ModelConfigResponse
import com.example.userserver.service.ModelConfigService
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/admin/models")
class ModelConfigController(
    private val service: ModelConfigService,
) {
    /** 获取所有模型配置 */
    @GetMapping
    fun list(@RequestParam keyword: String? = null): ResponseEntity<ApiResponse<List<ModelConfigResponse>>> {
        return ResponseEntity.ok(ApiResponse.success(service.findAll(keyword)))
    }

    /** 获取单个模型配置 */
    @GetMapping("/{id}")
    fun get(@PathVariable id: Long): ResponseEntity<ApiResponse<ModelConfigResponse>> {
        return ResponseEntity.ok(ApiResponse.success(service.findById(id)))
    }

    /** 获取默认模型 */
    @GetMapping("/default")
    fun getDefault(): ResponseEntity<ApiResponse<ModelConfigResponse?>> {
        return ResponseEntity.ok(ApiResponse.success(service.findDefault()))
    }

    /** 新增模型配置 */
    @PostMapping
    fun create(@Valid @RequestBody request: ModelConfigRequest): ResponseEntity<ApiResponse<ModelConfigResponse>> {
        return ResponseEntity.ok(ApiResponse.success(service.create(request)))
    }

    /** 更新模型配置 */
    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: ModelConfigRequest): ResponseEntity<ApiResponse<ModelConfigResponse>> {
        return ResponseEntity.ok(ApiResponse.success(service.update(id, request)))
    }

    /** 部分更新（Web 管理后台使用） */
    @PatchMapping("/{id}")
    fun patch(@PathVariable id: Long, @RequestBody request: Map<String, Any?>): ResponseEntity<ApiResponse<ModelConfigResponse>> {
        return ResponseEntity.ok(ApiResponse.success(service.partialUpdate(id, request)))
    }

    /** 设为默认 */
    @PostMapping("/{id}/set-default")
    fun setDefault(@PathVariable id: Long): ResponseEntity<ApiResponse<ModelConfigResponse>> {
        return ResponseEntity.ok(ApiResponse.success(service.setDefault(id)))
    }

    /** 删除模型配置 */
    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<ApiResponse<Unit>> {
        service.delete(id)
        return ResponseEntity.ok(ApiResponse.success(null, "已删除"))
    }
}
