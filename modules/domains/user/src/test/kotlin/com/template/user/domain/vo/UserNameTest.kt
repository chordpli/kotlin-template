package com.template.user.domain.vo

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("UserName Value Object")
class UserNameTest {
    @Nested
    @DisplayName("of()")
    inner class Of {
        @Test
        fun `should create user name with valid input`() {
            val name = UserName.of("John", "Doe")

            assertThat(name.firstName).isEqualTo("John")
            assertThat(name.lastName).isEqualTo("Doe")
        }

        @Test
        fun `should trim whitespace`() {
            val name = UserName.of("  John  ", "  Doe  ")

            assertThat(name.firstName).isEqualTo("John")
            assertThat(name.lastName).isEqualTo("Doe")
        }

        @Test
        fun `should throw exception for blank first name`() {
            assertThatThrownBy { UserName.of("", "Doe") }
                .isInstanceOf(IllegalArgumentException::class.java)
                .hasMessageContaining("First name cannot be blank")
        }

        @Test
        fun `should throw exception for blank last name`() {
            assertThatThrownBy { UserName.of("John", "") }
                .isInstanceOf(IllegalArgumentException::class.java)
                .hasMessageContaining("Last name cannot be blank")
        }

        @Test
        fun `should throw exception for first name exceeding max length`() {
            val longName = "A".repeat(51)

            assertThatThrownBy { UserName.of(longName, "Doe") }
                .isInstanceOf(IllegalArgumentException::class.java)
                .hasMessageContaining("cannot exceed")
        }

        @Test
        fun `should throw exception for last name exceeding max length`() {
            val longName = "A".repeat(51)

            assertThatThrownBy { UserName.of("John", longName) }
                .isInstanceOf(IllegalArgumentException::class.java)
                .hasMessageContaining("cannot exceed")
        }

        @Test
        fun `should allow names at max length`() {
            val maxLengthName = "A".repeat(50)

            val name = UserName.of(maxLengthName, maxLengthName)

            assertThat(name.firstName).hasSize(50)
            assertThat(name.lastName).hasSize(50)
        }
    }

    @Nested
    @DisplayName("ofOrNull()")
    inner class OfOrNull {
        @Test
        fun `should return UserName for valid input`() {
            val result = UserName.ofOrNull("John", "Doe")

            assertThat(result).isNotNull
            assertThat(result!!.firstName).isEqualTo("John")
        }

        @Test
        fun `should return null for null first name`() {
            val result = UserName.ofOrNull(null, "Doe")

            assertThat(result).isNull()
        }

        @Test
        fun `should return null for null last name`() {
            val result = UserName.ofOrNull("John", null)

            assertThat(result).isNull()
        }

        @Test
        fun `should return null for blank first name`() {
            val result = UserName.ofOrNull("", "Doe")

            assertThat(result).isNull()
        }

        @Test
        fun `should return null for invalid length`() {
            val longName = "A".repeat(51)

            val result = UserName.ofOrNull(longName, "Doe")

            assertThat(result).isNull()
        }
    }

    @Nested
    @DisplayName("properties")
    inner class Properties {
        @Test
        fun `fullName should combine first and last name`() {
            val name = UserName.of("John", "Doe")

            assertThat(name.fullName).isEqualTo("John Doe")
        }

        @Test
        fun `initials should return uppercase initials`() {
            val name = UserName.of("john", "doe")

            assertThat(name.initials).isEqualTo("JD")
        }
    }

    @Nested
    @DisplayName("equality")
    inner class Equality {
        @Test
        fun `names with same values should be equal`() {
            val name1 = UserName.of("John", "Doe")
            val name2 = UserName.of("John", "Doe")

            assertThat(name1).isEqualTo(name2)
        }

        @Test
        fun `names with different values should not be equal`() {
            val name1 = UserName.of("John", "Doe")
            val name2 = UserName.of("Jane", "Smith")

            assertThat(name1).isNotEqualTo(name2)
        }

        @Test
        fun `names with different first name should not be equal`() {
            val name1 = UserName.of("John", "Doe")
            val name2 = UserName.of("Jane", "Doe")

            assertThat(name1).isNotEqualTo(name2)
        }
    }
}
