package com.template.user.domain.vo

/**
 * 사용자 계정 상태.
 */
enum class UserStatus {
    /**
     * 사용자가 등록했지만 아직 이메일 인증을 완료하지 않음.
     */
    PENDING_VERIFICATION,

    /**
     * 사용자 계정이 활성 상태이며 시스템에 접근할 수 있음.
     */
    ACTIVE,

    /**
     * 사용자 계정이 비활성화됨.
     */
    INACTIVE,

    /**
     * 정책 위반으로 인해 사용자 계정이 정지됨.
     */
    SUSPENDED,

    /**
     * 로그인 시도 초과로 계정이 잠김.
     */
    LOCKED,

    /**
     * 사용자 계정이 영구적으로 삭제됨.
     */
    DELETED,

    ;

    fun canLogin(): Boolean = this in listOf(ACTIVE, PENDING_VERIFICATION)

    fun canBeActivated(): Boolean = this in listOf(PENDING_VERIFICATION, INACTIVE)

    fun canBeDeactivated(): Boolean = this == ACTIVE

    fun canBeSuspended(): Boolean = this in listOf(ACTIVE, INACTIVE)

    fun canBeUnlocked(): Boolean = this == LOCKED
}
