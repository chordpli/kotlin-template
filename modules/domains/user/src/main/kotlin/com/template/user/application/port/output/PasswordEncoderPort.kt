package com.template.user.application.port.output

/**
 * 비밀번호 인코딩 아웃풋 포트.
 *
 * 도메인 계층이 특정 해싱 알고리즘(Argon2, bcrypt 등)에
 * 의존하지 않도록 추상화합니다.
 */
interface PasswordEncoderPort {
    /**
     * 평문 비밀번호를 해시합니다.
     *
     * @param rawPassword 평문 비밀번호
     * @return 해시된 비밀번호 문자열
     */
    fun encode(rawPassword: String): String

    /**
     * 평문 비밀번호와 해시된 비밀번호가 일치하는지 확인합니다.
     *
     * @param rawPassword 평문 비밀번호
     * @param encodedPassword 해시된 비밀번호
     * @return 일치 여부
     */
    fun matches(
        rawPassword: String,
        encodedPassword: String,
    ): Boolean
}
