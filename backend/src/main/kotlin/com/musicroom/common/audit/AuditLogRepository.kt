package com.musicroom.common.audit

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AuditLogRepository : JpaRepository<AuditLogEntity, Long> {
    fun findTop100ByUserIdOrderByCreatedAtDesc(userId: UUID): List<AuditLogEntity>
}
