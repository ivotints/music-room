package com.musicroom.common.audit

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Captures client metadata required by subject section V.6:
 * Platform (Android/iOS/Web), Device model, Application Version.
 * In Stage 1 this will also persist mutating/all requests into `audit_logs`.
 */
@Component
class ClientMetadataFilter : OncePerRequestFilter() {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        const val HEADER_PLATFORM = "X-Platform"
        const val HEADER_DEVICE = "X-Device"
        const val HEADER_APP_VERSION = "X-App-Version"
        const val ATTR_METADATA = "clientMetadata"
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
            if (!request.requestURI.startsWith("/api/v1/health")) {
                log.info(
                    "http_request method={} path={} status={} platform={} device={} appVersion={}",
                    request.method,
                    request.requestURI,
                    response.status,
                    metadata.platform,
                    metadata.device,
                    metadata.appVersion,
                )
            }
        }
    }
}
