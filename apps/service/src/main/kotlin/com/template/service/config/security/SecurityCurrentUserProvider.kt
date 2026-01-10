package com.template.service.config.security

import com.template.common.security.CurrentUser
import com.template.common.security.CurrentUserProvider
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.stereotype.Component

/**
 * CurrentUserProvider의 Spring Security 기반 구현체.
 *
 * Spring Security의 SecurityContext에서 현재 사용자를 조회합니다.
 * 이 구현체는 다음을 지원합니다:
 * - 사용자 ID가 포함된 커스텀 UserDetails
 * - 사용자명 파싱을 통한 Basic 인증
 * - 익명/비인증 요청
 *
 * JWT/OAuth2 인증의 경우, 추가 클레임과 함께 CustomUserDetails를 확장하세요.
 */
@Component
class SecurityCurrentUserProvider : CurrentUserProvider {
    override fun getCurrentUser(): CurrentUser {
        val authentication = SecurityContextHolder.getContext().authentication
        if (authentication == null || !authentication.isAuthenticated) {
            return CurrentUser.ANONYMOUS
        }

        return when (val principal = authentication.principal) {
            // 사용자 ID가 포함된 커스텀 UserDetails
            is CustomUserDetails ->
                CurrentUser(
                    id = principal.userId,
                    email = principal.username,
                    roles = principal.authorities.map { it.authority.removePrefix("ROLE_") }.toSet(),
                )
            // Basic 인증 또는 기타 UserDetails
            is UserDetails ->
                CurrentUser(
                    id = parseUserIdFromUsername(principal.username),
                    email = principal.username,
                    roles = principal.authorities.map { it.authority.removePrefix("ROLE_") }.toSet(),
                )
            // 익명 인증
            is String ->
                if (principal == "anonymousUser") {
                    CurrentUser.ANONYMOUS
                } else {
                    CurrentUser(
                        id = parseUserIdFromUsername(principal),
                        email = principal,
                        roles = authentication.authorities.map { it.authority.removePrefix("ROLE_") }.toSet(),
                    )
                }
            else -> CurrentUser.ANONYMOUS
        }
    }

    /**
     * 사용자명에서 사용자 ID를 파싱 시도합니다.
     *
     * 개발/테스트용으로, 사용자명이 숫자인 경우 ID로 사용합니다.
     * 그렇지 않으면 SYSTEM 사용자 ID를 반환합니다.
     *
     * 프로덕션에서는 적절한 사용자 조회 또는
     * JWT 클레임 파싱으로 대체되어야 합니다.
     */
    private fun parseUserIdFromUsername(username: String): Long = username.toLongOrNull() ?: CurrentUser.SYSTEM.id
}

/**
 * 사용자 ID를 포함하는 커스텀 UserDetails 구현체.
 *
 * 데이터베이스에서 사용자를 로드하거나 JWT 토큰을 파싱할 때 사용합니다.
 *
 * 사용 예시:
 * ```kotlin
 * @Service
 * class CustomUserDetailsService : UserDetailsService {
 *     override fun loadUserByUsername(username: String): UserDetails {
 *         val user = userRepository.findByEmail(username)
 *             ?: throw UsernameNotFoundException("User not found")
 *         return CustomUserDetails(
 *             userId = user.id,
 *             username = user.email,
 *             password = user.password,
 *             authorities = user.roles.map { SimpleGrantedAuthority("ROLE_$it") }
 *         )
 *     }
 * }
 * ```
 */
data class CustomUserDetails(
    val userId: Long,
    private val username: String,
    private val password: String = "",
    private val authorities: Collection<org.springframework.security.core.GrantedAuthority> = emptyList(),
    private val enabled: Boolean = true,
    private val accountNonExpired: Boolean = true,
    private val accountNonLocked: Boolean = true,
    private val credentialsNonExpired: Boolean = true,
) : UserDetails {
    override fun getAuthorities() = authorities

    override fun getPassword() = password

    override fun getUsername() = username

    override fun isEnabled() = enabled

    override fun isAccountNonExpired() = accountNonExpired

    override fun isAccountNonLocked() = accountNonLocked

    override fun isCredentialsNonExpired() = credentialsNonExpired
}
