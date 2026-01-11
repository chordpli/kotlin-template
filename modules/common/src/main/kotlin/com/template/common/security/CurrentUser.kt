package com.template.common.security

/**
 * 현재 인증된 사용자를 나타냅니다.
 *
 * 애플리케이션의 모든 레이어에서 사용할 수 있는
 * 프레임워크 독립적인 사용자 신원 표현입니다.
 *
 * @property id 사용자의 고유 식별자 (TSID)
 * @property email 사용자의 이메일 주소
 * @property roles 사용자에게 할당된 역할 이름 집합
 */
data class CurrentUser(
    val id: Long,
    val email: String,
    val roles: Set<String> = emptySet(),
) {
    companion object {
        /**
         * 백그라운드 작업, 예약된 태스크 및 시스템 작업을 위한 시스템 사용자.
         */
        val SYSTEM =
            CurrentUser(
                id = 0L,
                email = "system@template.com",
                roles = setOf("SYSTEM"),
            )

        /**
         * 인증되지 않은 요청을 위한 익명 사용자.
         */
        val ANONYMOUS =
            CurrentUser(
                id = -1L,
                email = "anonymous@template.com",
                roles = emptySet(),
            )
    }

    /**
     * 이 사용자가 지정된 역할을 가지고 있으면 true를 반환합니다.
     */
    fun hasRole(role: String): Boolean = roles.contains(role)

    /**
     * 이 사용자가 지정된 역할 중 하나라도 가지고 있으면 true를 반환합니다.
     */
    fun hasAnyRole(vararg roles: String): Boolean = roles.any { this.roles.contains(it) }

    /**
     * 시스템 사용자이면 true를 반환합니다.
     */
    val isSystem: Boolean get() = id == SYSTEM.id

    /**
     * 익명 사용자이면 true를 반환합니다.
     */
    val isAnonymous: Boolean get() = id == ANONYMOUS.id
}
