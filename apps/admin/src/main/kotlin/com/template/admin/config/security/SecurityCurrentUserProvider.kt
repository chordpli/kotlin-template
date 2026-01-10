package com.template.admin.config.security

import com.template.common.security.CurrentUser
import com.template.common.security.CurrentUserProvider
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.stereotype.Component

/**
 * Admin 앱을 위한 Spring Security 기반 CurrentUserProvider 구현체입니다.
 */
@Component
class SecurityCurrentUserProvider : CurrentUserProvider {
    override fun getCurrentUser(): CurrentUser {
        val authentication = SecurityContextHolder.getContext().authentication
        if (authentication == null || !authentication.isAuthenticated) {
            return CurrentUser.ANONYMOUS
        }

        return when (val principal = authentication.principal) {
            is CustomUserDetails ->
                CurrentUser(
                    id = principal.userId,
                    email = principal.username,
                    roles = principal.authorities.map { it.authority.removePrefix("ROLE_") }.toSet(),
                )
            is UserDetails ->
                CurrentUser(
                    id = parseUserIdFromUsername(principal.username),
                    email = principal.username,
                    roles = principal.authorities.map { it.authority.removePrefix("ROLE_") }.toSet(),
                )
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

    private fun parseUserIdFromUsername(username: String): Long = username.toLongOrNull() ?: CurrentUser.SYSTEM.id
}

/**
 * Admin 앱을 위한 커스텀 UserDetails 구현체입니다.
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
