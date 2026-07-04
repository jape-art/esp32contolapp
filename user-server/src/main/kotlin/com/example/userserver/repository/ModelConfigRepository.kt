package com.example.userserver.repository

import com.example.userserver.entity.ModelConfig
import org.springframework.data.jpa.repository.JpaRepository

interface ModelConfigRepository : JpaRepository<ModelConfig, Long> {
    fun findByModelIdContainingIgnoreCaseOrModelNameContainingIgnoreCase(modelId: String, modelName: String): List<ModelConfig>
    fun findByIsDefaultTrue(): ModelConfig?
    fun existsByModelId(modelId: String): Boolean
}
