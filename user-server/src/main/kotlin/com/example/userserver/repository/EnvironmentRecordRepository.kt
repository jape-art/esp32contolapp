package com.example.userserver.repository

import com.example.userserver.entity.EnvironmentRecord
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDateTime

interface EnvironmentRecordRepository : JpaRepository<EnvironmentRecord, Long> {
    /** 查询指定时间范围的数据 */
    fun findByCreatedAtBetweenOrderByCreatedAtAsc(start: LocalDateTime, end: LocalDateTime): List<EnvironmentRecord>

    /** 查询最新的一条记录 */
    fun findTopByOrderByCreatedAtDesc(): EnvironmentRecord?
}
