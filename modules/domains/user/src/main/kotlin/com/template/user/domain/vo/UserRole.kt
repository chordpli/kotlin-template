package com.template.user.domain.vo

/**
 * 사용자 역할.
 *
 * Spring Security의 GrantedAuthority와 매핑됩니다.
 */
enum class UserRole {
    /**
     * 일반 사용자.
     */
    USER,

    /**
     * 관리자.
     */
    ADMIN,

    ;

    /**
     * 관리자 권한이 있는지 확인합니다.
     */
    fun hasAdminPrivileges(): Boolean = this == ADMIN

    /**
     * Spring Security 호환 권한 문자열을 반환합니다.
     */
    fun toAuthority(): String = "ROLE_$name"
}
