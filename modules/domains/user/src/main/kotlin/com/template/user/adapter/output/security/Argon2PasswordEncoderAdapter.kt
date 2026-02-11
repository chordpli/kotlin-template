package com.template.user.adapter.output.security

import com.template.user.application.port.output.PasswordEncoderPort
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.stereotype.Component

/**
 * Argon2id 기반 비밀번호 인코더 어댑터.
 *
 * TODO: 구현해야 할 내용:
 * 1. Spring Security의 Argon2PasswordEncoder 사용
 *    - saltLength: 16, hashLength: 32
 *    - parallelism: 1, memory: 65536 (64MB), iterations: 3
 * 2. encode(): rawPassword → Argon2id 해시
 * 3. matches(): rawPassword + encodedPassword → 일치 여부
 *
 * 참고: SEC-01 (평문 비밀번호 저장 여부 확인) 테스트 통과 필요
 */
@Component
class Argon2PasswordEncoderAdapter : PasswordEncoderPort {
    // 파라미터: saltLength, hashLength, parallelism, memory(KB), iterations
    private val encoder = Argon2PasswordEncoder(16, 32, 1, 65536, 3)

    override fun encode(rawPassword: String): String {
        return encoder.encode(rawPassword)
    }

    override fun matches(
        rawPassword: String,
        encodedPassword: String,
    ): Boolean {
        return encoder.matches(rawPassword, encodedPassword)
    }
}
