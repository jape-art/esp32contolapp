package com.example.userserver.service

import com.example.userserver.dto.ModelConfigRequest
import com.example.userserver.dto.ModelConfigResponse
import com.example.userserver.entity.ModelConfig
import com.example.userserver.repository.ModelConfigRepository
import com.example.userserver.util.AESUtil
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ModelConfigService(
    private val repository: ModelConfigRepository,
) {
    /** 查询所有模型配置 */
    fun findAll(keyword: String? = null): List<ModelConfigResponse> {
        val list = if (keyword.isNullOrBlank()) {
            repository.findAll()
        } else {
            repository.findByModelIdContainingIgnoreCaseOrModelNameContainingIgnoreCase(keyword, keyword)
        }
        return list.map { it.toResponse() }
    }

    /** 查询单个 */
    fun findById(id: Long): ModelConfigResponse {
        val config = repository.findById(id).orElseThrow { BusinessException("模型配置不存在") }
        return config.toResponse()
    }

    /** 获取默认模型 */
    fun findDefault(): ModelConfigResponse? {
        return repository.findByIsDefaultTrue()?.toResponse()
    }

    /** 获取默认模型实体（内部使用） */
    fun findDefaultEntity(): ModelConfig {
        return repository.findByIsDefaultTrue()
            ?: repository.findAll().firstOrNull()
            ?: throw BusinessException("请先添加模型配置")
    }

    /** 获取模型实体（内部使用） */
    fun findEntityById(id: Long): ModelConfig {
        return repository.findById(id).orElseThrow { BusinessException("模型配置不存在") }
    }

    /** 添加模型配置 */
    @Transactional
    fun create(request: ModelConfigRequest): ModelConfigResponse {
        if (repository.existsByModelId(request.modelId)) {
            throw BusinessException("模型ID已存在: ${request.modelId}")
        }
        if (request.isDefault) {
            clearDefaultFlag()
        }
        val config = ModelConfig(
            modelId = request.modelId,
            modelName = request.modelName,
            apiBaseUrl = request.apiBaseUrl.trimEnd('/'),
            apiKeyEncrypted = AESUtil.encrypt(request.apiKey),
            temperature = request.temperature,
            maxTokens = request.maxTokens,
            isDefault = request.isDefault,
        )
        return repository.save(config).toResponse()
    }

    /** 更新模型配置 */
    @Transactional
    fun update(id: Long, request: ModelConfigRequest): ModelConfigResponse {
        val config = repository.findById(id).orElseThrow { BusinessException("模型配置不存在") }

        if (request.isDefault) {
            clearDefaultFlag()
        }
        config.modelId = request.modelId
        config.modelName = request.modelName
        config.apiBaseUrl = request.apiBaseUrl.trimEnd('/')
        config.apiKeyEncrypted = AESUtil.encrypt(request.apiKey)
        config.temperature = request.temperature
        config.maxTokens = request.maxTokens
        config.isDefault = request.isDefault

        return repository.save(config).toResponse()
    }

    /** 删除模型配置 */
    @Transactional
    fun delete(id: Long) {
        val config = repository.findById(id).orElseThrow { BusinessException("模型配置不存在") }
        repository.delete(config)
    }

    /** 设为默认 */
    @Transactional
    fun setDefault(id: Long): ModelConfigResponse {
        clearDefaultFlag()
        val config = repository.findById(id).orElseThrow { BusinessException("模型配置不存在") }
        config.isDefault = true
        return repository.save(config).toResponse()
    }

    /** 部分更新（从 Web 管理后台使用） */
    @Transactional
    fun partialUpdate(id: Long, request: Map<String, Any?>): ModelConfigResponse {
        val config = repository.findById(id).orElseThrow { BusinessException("模型配置不存在") }
        request["modelId"]?.let { config.modelId = it.toString() }
        request["modelName"]?.let { config.modelName = it.toString() }
        request["apiBaseUrl"]?.let { config.apiBaseUrl = it.toString().trimEnd('/') }
        request["apiKey"]?.let { config.apiKeyEncrypted = AESUtil.encrypt(it.toString()) }
        request["temperature"]?.let { config.temperature = (it as Number).toDouble() }
        request["maxTokens"]?.let { config.maxTokens = (it as Number).toInt() }
        request["isDefault"]?.let {
            if (it == true) clearDefaultFlag()
            config.isDefault = it as Boolean
        }
        return repository.save(config).toResponse()
    }

    private fun clearDefaultFlag() {
        repository.findByIsDefaultTrue()?.let { old ->
            old.isDefault = false
            repository.save(old)
        }
    }

    private fun ModelConfig.toResponse() = ModelConfigResponse(
        id = id,
        modelId = modelId,
        modelName = modelName,
        apiBaseUrl = apiBaseUrl,
        temperature = temperature,
        maxTokens = maxTokens,
        isDefault = isDefault,
        createdAt = createdAt.toString(),
    )
}
