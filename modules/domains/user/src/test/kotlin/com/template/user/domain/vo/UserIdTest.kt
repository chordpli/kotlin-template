package com.template.user.domain.vo

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("UserId Value Object")
class UserIdTest {
    @Nested
    @DisplayName("generate()")
    inner class Generate {
        @Test
        fun `should generate unique ids`() {
            val id1 = UserId.generate()
            val id2 = UserId.generate()

            assertThat(id1).isNotEqualTo(id2)
        }

        @Test
        fun `should generate positive ids`() {
            val id = UserId.generate()

            assertThat(id.value).isGreaterThan(0)
        }

        @Test
        fun `generated ids should be time-sorted`() {
            val id1 = UserId.generate()
            Thread.sleep(1) // Ensure different timestamp
            val id2 = UserId.generate()

            assertThat(id2.value).isGreaterThan(id1.value)
        }
    }

    @Nested
    @DisplayName("from()")
    inner class From {
        @Test
        fun `should create UserId from valid long`() {
            val id = UserId.from(12345L)

            assertThat(id.value).isEqualTo(12345L)
        }

        @Test
        fun `should throw exception for zero value`() {
            assertThatThrownBy { UserId.from(0) }
                .isInstanceOf(IllegalArgumentException::class.java)
                .hasMessageContaining("positive")
        }

        @Test
        fun `should throw exception for negative value`() {
            assertThatThrownBy { UserId.from(-1) }
                .isInstanceOf(IllegalArgumentException::class.java)
                .hasMessageContaining("positive")
        }
    }

    @Nested
    @DisplayName("fromString()")
    inner class FromString {
        @Test
        fun `should create UserId from TSID string`() {
            val originalId = UserId.generate()
            val tsidString = originalId.toTsidString()

            val reconstructedId = UserId.fromString(tsidString)

            assertThat(reconstructedId).isEqualTo(originalId)
        }
    }

    @Nested
    @DisplayName("toTsidString()")
    inner class ToTsidString {
        @Test
        fun `should return TSID string representation`() {
            val id = UserId.generate()
            val tsidString = id.toTsidString()

            assertThat(tsidString).isNotBlank()
            assertThat(tsidString.length).isLessThanOrEqualTo(13)
        }

        @Test
        fun `TSID string should be consistent`() {
            val id = UserId.generate()

            assertThat(id.toTsidString()).isEqualTo(id.toTsidString())
        }
    }

    @Nested
    @DisplayName("equality")
    inner class Equality {
        @Test
        fun `ids with same value should be equal`() {
            val id1 = UserId.from(12345L)
            val id2 = UserId.from(12345L)

            assertThat(id1).isEqualTo(id2)
            assertThat(id1.hashCode()).isEqualTo(id2.hashCode())
        }

        @Test
        fun `ids with different value should not be equal`() {
            val id1 = UserId.from(12345L)
            val id2 = UserId.from(67890L)

            assertThat(id1).isNotEqualTo(id2)
        }
    }

    @Nested
    @DisplayName("toString()")
    inner class ToString {
        @Test
        fun `should return string representation of value`() {
            val id = UserId.from(12345L)

            assertThat(id.toString()).isEqualTo("12345")
        }
    }
}
