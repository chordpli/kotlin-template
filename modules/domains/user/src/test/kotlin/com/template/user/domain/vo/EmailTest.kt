package com.template.user.domain.vo

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@DisplayName("Email Value Object")
class EmailTest {
    @Nested
    @DisplayName("of()")
    inner class Of {
        @ParameterizedTest
        @ValueSource(
            strings = [
                "test@example.com",
                "user.name@domain.org",
                "user+tag@example.co.kr",
                "USER@EXAMPLE.COM",
            ],
        )
        fun `should create email with valid format`(email: String) {
            val result = Email.of(email)

            assertThat(result.value).isEqualTo(email.lowercase().trim())
        }

        @Test
        fun `should normalize email to lowercase`() {
            val email = Email.of("TEST@EXAMPLE.COM")

            assertThat(email.value).isEqualTo("test@example.com")
        }

        @Test
        fun `should trim whitespace`() {
            val email = Email.of("  test@example.com  ")

            assertThat(email.value).isEqualTo("test@example.com")
        }

        @ParameterizedTest
        @ValueSource(
            strings = [
                "",
                "   ",
                "invalid",
                "invalid@",
                "@example.com",
                "test@",
                "test@.com",
                "test@example",
            ],
        )
        fun `should throw exception for invalid format`(email: String) {
            assertThatThrownBy { Email.of(email) }
                .isInstanceOf(IllegalArgumentException::class.java)
        }

        @Test
        fun `should throw exception for blank email`() {
            assertThatThrownBy { Email.of("") }
                .isInstanceOf(IllegalArgumentException::class.java)
                .hasMessageContaining("blank")
        }
    }

    @Nested
    @DisplayName("ofOrNull()")
    inner class OfOrNull {
        @Test
        fun `should return Email for valid format`() {
            val result = Email.ofOrNull("test@example.com")

            assertThat(result).isNotNull
            assertThat(result!!.value).isEqualTo("test@example.com")
        }

        @Test
        fun `should return null for invalid format`() {
            val result = Email.ofOrNull("invalid")

            assertThat(result).isNull()
        }

        @Test
        fun `should return null for blank string`() {
            val result = Email.ofOrNull("")

            assertThat(result).isNull()
        }
    }

    @Nested
    @DisplayName("isValid()")
    inner class IsValid {
        @Test
        fun `should return true for valid email`() {
            assertThat(Email.isValid("test@example.com")).isTrue()
        }

        @Test
        fun `should return false for invalid email`() {
            assertThat(Email.isValid("invalid")).isFalse()
        }

        @Test
        fun `should return false for blank email`() {
            assertThat(Email.isValid("")).isFalse()
        }
    }

    @Nested
    @DisplayName("properties")
    inner class Properties {
        @Test
        fun `should extract domain`() {
            val email = Email.of("user@example.com")

            assertThat(email.domain).isEqualTo("example.com")
        }

        @Test
        fun `should extract local part`() {
            val email = Email.of("user.name@example.com")

            assertThat(email.localPart).isEqualTo("user.name")
        }
    }

    @Nested
    @DisplayName("equality")
    inner class Equality {
        @Test
        fun `emails with same value should be equal`() {
            val email1 = Email.of("test@example.com")
            val email2 = Email.of("TEST@EXAMPLE.COM")

            assertThat(email1).isEqualTo(email2)
        }

        @Test
        fun `emails with different value should not be equal`() {
            val email1 = Email.of("test1@example.com")
            val email2 = Email.of("test2@example.com")

            assertThat(email1).isNotEqualTo(email2)
        }
    }

    @Nested
    @DisplayName("toString()")
    inner class ToString {
        @Test
        fun `should return email value`() {
            val email = Email.of("test@example.com")

            assertThat(email.toString()).isEqualTo("test@example.com")
        }
    }
}
