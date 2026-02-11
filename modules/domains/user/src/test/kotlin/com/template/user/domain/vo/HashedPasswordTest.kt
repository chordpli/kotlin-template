package com.template.user.domain.vo

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("HashedPassword 값 객체")
class HashedPasswordTest {
    @Nested
    @DisplayName("of()")
    inner class Of {
        @Test
        fun `유효한 Argon2id 해시로 생성할 수 있다`() {
            val hash = "\$argon2id\$v=19\$m=65536,t=3,p=4\$someSaltHere\$someHashHere"
            val password = HashedPassword.of(hash)

            assertThat(password.value).isEqualTo(hash)
        }

        @Test
        fun `유효한 bcrypt 해시로 생성할 수 있다`() {
            val hash = "\$2a\$10\$someBcryptHashValue"
            val password = HashedPassword.of(hash)

            assertThat(password.value).isEqualTo(hash)
        }

        @Test
        fun `빈 문자열은 거부한다`() {
            org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
                HashedPassword.of("")
            }
        }

        @Test
        fun `유효하지 않은 해시 형식은 거부한다`() {
            org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
                HashedPassword.of("plainPassword123")
            }
        }
    }

    @Nested
    @DisplayName("toString()")
    inner class ToString {
        @Test
        fun `toString은 항상 PROTECTED를 반환한다`() {
            val password = HashedPassword.of("\$argon2id\$v=19\$m=65536,t=3,p=4\$someSalt\$someHash")

            assertThat(password.toString()).isEqualTo("[PROTECTED]")
        }
    }

    @Nested
    @DisplayName("dummy()")
    inner class Dummy {
        @Test
        fun `테스트용 더미 해시를 생성할 수 있다`() {
            val dummy = HashedPassword.dummy()

            assertThat(dummy.value).isNotBlank()
            assertThat(dummy.toString()).isEqualTo("[PROTECTED]")
        }
    }
}
