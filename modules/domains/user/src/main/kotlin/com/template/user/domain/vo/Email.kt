package com.template.user.domain.vo

import com.template.core.domain.model.SingleValueObject

/**
 * 유효성 검사를 포함한 이메일 값 객체.
 *
 * 생성 시점에 이메일 형식이 유효한지 확인합니다.
 */
@JvmInline
value class Email private constructor(
    override val value: String,
) : SingleValueObject<String> {
    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        /**
         * 형식이 유효하면 Email을 생성하고, 그렇지 않으면 IllegalArgumentException을 던집니다.
         */
        fun of(value: String): Email {
            val normalizedValue = value.trim().lowercase()
            require(normalizedValue.isNotBlank()) { "Email cannot be blank" }
            require(EMAIL_REGEX.matches(normalizedValue)) { "Invalid email format: $normalizedValue" }
            return Email(normalizedValue)
        }

        /**
         * 유효하면 Email을 생성하고, 그렇지 않으면 null을 반환합니다.
         */
        fun ofOrNull(value: String): Email? = runCatching { of(value) }.getOrNull()

        /**
         * 주어진 문자열이 유효한 이메일 형식인지 확인합니다.
         */
        fun isValid(value: String): Boolean {
            val normalizedValue = value.trim().lowercase()
            return normalizedValue.isNotBlank() && EMAIL_REGEX.matches(normalizedValue)
        }
    }

    val domain: String
        get() = value.substringAfter("@")

    val localPart: String
        get() = value.substringBefore("@")

    override fun toString(): String = value
}
