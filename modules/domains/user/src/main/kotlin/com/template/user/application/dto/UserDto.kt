package com.template.user.application.dto

import com.template.user.domain.model.User
import com.template.user.domain.vo.UserStatus
import java.time.Instant

/**
 * 사용자 응답 DTO.
 *
 * ID 표현에 TSID(Long)를 사용합니다.
 */
data class UserResponse(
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
        fun from(user: User): UserResponse =
            UserResponse(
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

/**
 * 사용자 생성 요청 DTO.
 */
data class CreateUserRequest(
    val email: String,
    val firstName: String,
    val lastName: String,
)

/**
 * 사용자 업데이트 요청 DTO.
 */
data class UpdateUserRequest(
    val firstName: String,
    val lastName: String,
)

/**
 * 사용자 이메일 변경 요청 DTO.
 */
data class ChangeEmailRequest(
    val email: String,
)
