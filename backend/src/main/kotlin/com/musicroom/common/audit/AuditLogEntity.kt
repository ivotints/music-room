package com.musicroom.common.audit

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "audit_logs")
class AuditLogEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "user_id")
    val userId: UUID? = null,

    @Column(name = "method", nullable = false, length = 10)
    val method: String,

    @Column(name = "path", nullable = false, length = 255)
    val path: String,

    @Column(name = "status_code", nullable = false)
    val statusCode: Int,

    @Column(name = "platform", nullable = false, length = 64)
    val platform: String,

    @Column(name = "device", nullable = false, length = 128)
    val device: String,

    @Column(name = "app_version", nullable = false, length = 32)
    val appVersion: String,

    @Column(name = "ip_address", length = 64)
    val ipAddress: String? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
)
