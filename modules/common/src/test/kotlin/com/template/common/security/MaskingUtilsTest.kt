package com.template.common.security

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("MaskingUtils")
class MaskingUtilsTest {
    @Nested
    @DisplayName("maskEmail()")
    inner class MaskEmail {
        @Test
        fun `SEC-16 - 이메일을 마스킹한다`() {
            val result = MaskingUtils.maskEmail("test@example.com")

            assertThat(result).isEqualTo("te***@example.com")
        }

        @Test
        fun `짧은 로컬파트도 마스킹한다`() {
            val result = MaskingUtils.maskEmail("ab@example.com")

            assertThat(result).isEqualTo("ab***@example.com")
        }

        @Test
        fun `한 글자 로컬파트도 처리한다`() {
            val result = MaskingUtils.maskEmail("a@example.com")

            assertThat(result).isEqualTo("a***@example.com")
        }
    }

    @Nested
    @DisplayName("maskPhone()")
    inner class MaskPhone {
        @Test
        fun `전화번호를 마스킹한다`() {
            val result = MaskingUtils.maskPhone("010-1234-5678")

            assertThat(result).isEqualTo("010-****-5678")
        }

        @Test
        fun `하이픈 없는 전화번호도 마스킹한다`() {
            val result = MaskingUtils.maskPhone("01012345678")

            assertThat(result).isEqualTo("010-****-5678")
        }
    }

    @Nested
    @DisplayName("maskName()")
    inner class MaskName {
        @Test
        fun `3글자 이름을 마스킹한다`() {
            val result = MaskingUtils.maskName("홍길동")

            assertThat(result).isEqualTo("홍*동")
        }

        @Test
        fun `2글자 이름을 마스킹한다`() {
            val result = MaskingUtils.maskName("홍길")

            assertThat(result).isEqualTo("홍*")
        }

        @Test
        fun `영문 이름을 마스킹한다`() {
            val result = MaskingUtils.maskName("John")

            assertThat(result).isEqualTo("J**n")
        }
    }
}
