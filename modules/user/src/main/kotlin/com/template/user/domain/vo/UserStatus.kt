package com.template.user.domain.vo

/**
 * User account status.
 */
enum class UserStatus {
    /**
     * User has registered but not yet verified their email.
     */
    PENDING_VERIFICATION,

    /**
     * User account is active and can access the system.
     */
    ACTIVE,

    /**
     * User account has been deactivated.
     */
    INACTIVE,

    /**
     * User account has been suspended due to policy violation.
     */
    SUSPENDED,

    /**
     * User account has been permanently deleted.
     */
    DELETED;

    fun canLogin(): Boolean = this == ACTIVE

    fun canBeActivated(): Boolean = this in listOf(PENDING_VERIFICATION, INACTIVE)

    fun canBeDeactivated(): Boolean = this == ACTIVE

    fun canBeSuspended(): Boolean = this in listOf(ACTIVE, INACTIVE)
}
