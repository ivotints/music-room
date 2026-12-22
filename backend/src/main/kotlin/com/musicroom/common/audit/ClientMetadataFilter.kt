package com.musicroom.common.audit

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

/**
 * Captures client metadata required by subject section V.6:
 * Platform (Android/iOS/Web), Device model, Application Version.
 * Persists requests asynchronously into `audit_logs` when AuditLogService is present.
 */
@Component
class ClientMetadataFilter(
    @Autowired(required = false)
    private val auditLogService: AuditLogService?,
) : OncePerRequestFilter() {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        const val HEADER_PLATFORM = "X-Platform"
        const val HEADER_DEVICE = "X-Device"
        const val HEADER_APP_VERSION = "X-App-Version"
        const val ATTR_METADATA = "clientMetadata"
        const val ATTR_USER_ID = "authenticatedUserId"

        private val SKIP_PREFIXES = listOf(
            "/api/v1/health",
            "/actuator",
            "/swagger-ui",
            "/v3/api-docs",
        )
    }

    data class ClientMetadata(
        val platform: String,
        val device: String,
        val appVersion: String,
    )

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val metadata = ClientMetadata(
            platform = request.getHeader(HEADER_PLATFORM)?.take(64)?.ifBlank { null } ?: "unknown",
            device = request.getHeader(HEADER_DEVICE)?.take(128)?.ifBlank { null } ?: "unknown",
            appVersion = request.getHeader(HEADER_APP_VERSION)?.take(32)?.ifBlank { null } ?: "unknown",
        )
        request.setAttribute(ATTR_METADATA, metadata)

        try {
            filterChain.doFilter(request, response)
        } finally {
            val path = request.requestURI
            if (SKIP_PREFIXES.none { path.startsWith(it) }) {
                val userId = request.getAttribute(ATTR_USER_ID) as? UUID
                val ip = request.remoteAddr
                log.info(
                    "http_request userId={} method={} path={} status={} platform={} device={} appVersion={} ip={}",
                    userId,
                    request.method,
                    path,
                    response.status,
                    metadata.platform,
                    metadata.device,
                    metadata.appVersion,
                    ip,
                )
                auditLogService?.record(
                    userId = userId,
                    method = request.method,
                    path = path,
                    statusCode = response.status,
                    platform = metadata.platform,
                    device = metadata.device,
                    appVersion = metadata.appVersion,
                    ipAddress = ip,
                )
            }
        }
    }
}
