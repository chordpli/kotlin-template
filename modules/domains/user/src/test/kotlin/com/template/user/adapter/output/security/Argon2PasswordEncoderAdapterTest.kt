package com.template.user.adapter.output.security

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Argon2PasswordEncoderAdapter 단위 테스트.
 */
@DisplayName("Argon2PasswordEncoderAdapter")
class Argon2PasswordEncoderAdapterTest {
    private lateinit var encoder: Argon2PasswordEncoderAdapter

    @BeforeEach
    fun setUp() {
        encoder = Argon2PasswordEncoderAdapter()
    }

    @Nested
    @DisplayName("encode()")
    inner class Encode {
        @Test
        fun `SEC-01 - 비밀번호를 Argon2id 형식으로 해싱한다`() {
            // given
            val rawPassword = "mySecurePassword123!"

            // when
            val encoded = encoder.encode(rawPassword)

            // then
            assertThat(encoded).startsWith("\$argon2id\$")
            assertThat(encoded).isNotEqualTo(rawPassword)
            assertThat(encoded.length).isGreaterThan(50)
        }

        @Test
        fun `SEC-01 - 같은 비밀번호라도 매번 다른 해시가 생성된다`() {
            // given
            val rawPassword = "samePassword"

            // when
            val hash1 = encoder.encode(rawPassword)
            val hash2 = encoder.encode(rawPassword)

            // then
            assertThat(hash1).isNotEqualTo(hash2)
            assertThat(hash1).startsWith("\$argon2id\$")
            assertThat(hash2).startsWith("\$argon2id\$")
        }
    }

    @Nested
    @DisplayName("matches()")
    inner class Matches {
        @Test
        fun `올바른 비밀번호는 해시와 일치한다`() {
            // given
            val rawPassword = "correctPassword"
            val encoded = encoder.encode(rawPassword)

            // when
            val result = encoder.matches(rawPassword, encoded)

            // then
            assertThat(result).isTrue()
        }

        @Test
        fun `틀린 비밀번호는 해시와 일치하지 않는다`() {
            // given
            val correctPassword = "correctPassword"
            val wrongPassword = "wrongPassword"
            val encoded = encoder.encode(correctPassword)

            // when
            val result = encoder.matches(wrongPassword, encoded)

            // then
            assertThat(result).isFalse()
        }
    }
}
