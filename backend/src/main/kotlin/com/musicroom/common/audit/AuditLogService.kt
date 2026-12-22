package com.musicroom.common.audit

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class AuditLogService(
    private val auditLogRepository: AuditLogRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Async
    fun record(
        userId: UUID?,
        method: String,
        path: String,
        statusCode: Int,
        platform: String,
        device: String,
        appVersion: String,
        ipAddress: String?,
    ) {
        try {
            auditLogRepository.save(
                AuditLogEntity(
                    userId = userId,
                    method = method.take(10),
                    path = path.take(255),
                    statusCode = statusCode,
                    platform = platform.take(64),
                    device = device.take(128),
                    appVersion = appVersion.take(32),
                    ipAddress = ipAddress?.take(64),
                ),
            )
        } catch (ex: Exception) {
            log.warn("Failed to persist audit log for {} {}: {}", method, path, ex.message)
        }
    }
}
