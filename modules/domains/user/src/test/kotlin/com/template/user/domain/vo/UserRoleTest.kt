package com.template.user.domain.vo

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("UserRole 열거형")
class UserRoleTest {
    @Test
    fun `USER는 관리자 권한이 없다`() {
        assertThat(UserRole.USER.hasAdminPrivileges()).isFalse()
    }

    @Test
    fun `ADMIN은 관리자 권한이 있다`() {
        assertThat(UserRole.ADMIN.hasAdminPrivileges()).isTrue()
    }

    @Test
    fun `toAuthority는 ROLE_ 접두사를 붙인다`() {
        assertThat(UserRole.USER.toAuthority()).isEqualTo("ROLE_USER")
        assertThat(UserRole.ADMIN.toAuthority()).isEqualTo("ROLE_ADMIN")
    }
}
