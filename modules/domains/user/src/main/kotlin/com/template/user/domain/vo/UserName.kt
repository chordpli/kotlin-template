package com.template.user.domain.vo

import com.template.core.domain.model.ValueObject

/**
 * 사용자 이름 값 객체.
 *
 * 유효성 검사를 포함하여 사용자의 전체 이름을 표현합니다.
 */
data class UserName(
    val firstName: String,
    val lastName: String,
) : ValueObject {
    init {
        require(firstName.isNotBlank()) { "First name cannot be blank" }
        require(lastName.isNotBlank()) { "Last name cannot be blank" }
        require(firstName.length <= MAX_LENGTH) { "First name cannot exceed $MAX_LENGTH characters" }
        require(lastName.length <= MAX_LENGTH) { "Last name cannot exceed $MAX_LENGTH characters" }
    }

    val fullName: String
        get() = "$firstName $lastName"

    val initials: String
        get() = "${firstName.first().uppercaseChar()}${lastName.first().uppercaseChar()}"

    companion object {
        private const val MAX_LENGTH = 50

        fun of(
            firstName: String,
            lastName: String,
        ): UserName = UserName(firstName.trim(), lastName.trim())

        fun ofOrNull(
            firstName: String?,
            lastName: String?,
        ): UserName? =
            if (!firstName.isNullOrBlank() && !lastName.isNullOrBlank()) {
                runCatching { of(firstName, lastName) }.getOrNull()
            } else {
                null
            }
    }
}
