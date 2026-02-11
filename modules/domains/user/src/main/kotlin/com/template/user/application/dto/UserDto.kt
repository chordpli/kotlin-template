package com.template.user.application.dto

import com.template.user.domain.model.User
import com.template.user.domain.vo.UserStatus
import java.time.Instant

/**
 * 사용자 응답 데이터 (Application Level).
 */
data class UserResult(
    val id: Long,
    val email: String,
    val firstName: String,
    val lastName: String,
    val fullName: String,
    val status: UserStatus,
    val lastLoginAt: Instant?,
    val createdAt: Instant,
) {
    companion object {
        fun from(user: User): UserResult =
            UserResult(
                id = user.id.value,
                email = user.email.value,
                firstName = user.name.firstName,
                lastName = user.name.lastName,
                fullName = user.name.fullName,
                status = user.status,
                lastLoginAt = user.lastLoginAt,
                createdAt = user.createdAt,
            )
    }
}
