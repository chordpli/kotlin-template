package com.template.user.domain.vo

import com.template.core.domain.model.SingleValueObject

/**
 * Email value object with validation.
 *
 * Ensures email format is valid at creation time.
 */
@JvmInline
value class Email private constructor(override val value: String) : SingleValueObject<String> {

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        /**
         * Creates an Email if the format is valid, throws IllegalArgumentException otherwise.
         */
        fun of(value: String): Email {
            require(value.isNotBlank()) { "Email cannot be blank" }
            require(EMAIL_REGEX.matches(value)) { "Invalid email format: $value" }
            return Email(value.lowercase().trim())
        }

        /**
         * Creates an Email if valid, returns null otherwise.
         */
        fun ofOrNull(value: String): Email? =
            runCatching { of(value) }.getOrNull()

        /**
         * Checks if the given string is a valid email format.
         */
        fun isValid(value: String): Boolean =
            value.isNotBlank() && EMAIL_REGEX.matches(value)
    }

    val domain: String
        get() = value.substringAfter("@")

    val localPart: String
        get() = value.substringBefore("@")

    override fun toString(): String = value
}
