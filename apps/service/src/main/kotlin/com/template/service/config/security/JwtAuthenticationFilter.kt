package com.template.service.config.security

import com.template.user.application.port.output.TokenProviderPort
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * JWT 인증 필터.
 *
 * Authorization 헤더에서 Bearer 토큰을 추출하고 검증합니다.
 * 유효한 토큰이면 SecurityContextHolder에 CustomUserDetails 기반 Authentication을 설정합니다.
 * 유효하지 않으면 그냥 통과합니다 (SecurityConfig에서 인증 필요 여부 결정).
 */
@Component
class JwtAuthenticationFilter(private val tokenProvider: TokenProviderPort) : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val token = extractToken(request)

        if (token != null) {
            val userId = tokenProvider.validateAndGetUserId(token)
            if (userId != null) {
                val role = tokenProvider.getRoleFromToken(token)
                val email = tokenProvider.getEmailFromToken(token)

                val authorities = listOfNotNull(
                    role?.toAuthority()?.let { SimpleGrantedAuthority(it) }
                )

                val principal = CustomUserDetails(
                    userId = userId.value,
                    username = email ?: userId.value.toString(),
                    authorities = authorities,
                )

                val authentication = UsernamePasswordAuthenticationToken(
                    principal, null, authorities,
                )

                SecurityContextHolder.getContext().authentication = authentication
            }
        }

        filterChain.doFilter(request, response)
    }

    private fun extractToken(request: HttpServletRequest): String? {
        val header = request.getHeader("Authorization") ?: return null
        return if (header.startsWith("Bearer ")) {
            header.substring(7)
        } else {
            null
        }
    }
}
