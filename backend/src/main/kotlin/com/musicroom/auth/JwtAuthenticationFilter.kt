package com.musicroom.auth

import com.musicroom.common.audit.ClientMetadataFilter
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

data class AuthPrincipal(
    val userId: UUID,
    val email: String,
)

/**
 * Registered explicitly inside SecurityConfig (not @Component) to avoid double servlet registration.
 */
class JwtAuthenticationFilter(
    private val jwtService: JwtService,
) : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val header = request.getHeader("Authorization")
        if (header != null && header.startsWith("Bearer ")) {
            val token = header.removePrefix("Bearer ").trim()
            val claims = jwtService.parseAccessToken(token)
            if (claims != null) {
                val principal = AuthPrincipal(userId = claims.userId, email = claims.email)
                val auth = UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    listOf(SimpleGrantedAuthority("ROLE_USER")),
                )
                SecurityContextHolder.getContext().authentication = auth
                request.setAttribute(ClientMetadataFilter.ATTR_USER_ID, claims.userId)
            }
        }
        filterChain.doFilter(request, response)
    }
}
