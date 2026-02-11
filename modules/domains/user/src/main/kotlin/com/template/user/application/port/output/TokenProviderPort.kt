package com.template.user.application.port.output

import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserRole

/**
 * JWT 토큰 제공 아웃풋 포트.
 *
 * Access Token과 Refresh Token의 생성, 검증, 파싱을 추상화합니다.
 * RS256 알고리즘 사용을 전제합니다.
 */
interface TokenProviderPort {
    /**
     * Access Token을 생성합니다.
     *
     * @param userId 사용자 ID
     * @param email 사용자 이메일
     * @param role 사용자 역할
     * @return JWT Access Token 문자열
     */
    fun generateAccessToken(
        userId: UserId,
        email: String,
        role: UserRole,
    ): String

    /**
     * Refresh Token 문자열을 생성합니다.
     *
     * @return 랜덤 Refresh Token 문자열
     */
    fun generateRefreshToken(): String

    /**
     * Access Token을 검증하고 UserId를 추출합니다.
     *
     * @param token JWT Access Token
     * @return 유효한 경우 UserId, 유효하지 않은 경우 null
     */
    fun validateAndGetUserId(token: String): UserId?

    /**
     * Access Token에서 역할을 추출합니다.
     *
     * @param token JWT Access Token
     * @return 유효한 경우 UserRole, 유효하지 않은 경우 null
     */
    fun getRoleFromToken(token: String): UserRole?

    /**
     * Access Token에서 이메일을 추출합니다.
     *
     * @param token JWT Access Token
     * @return 유효한 경우 이메일, 유효하지 않은 경우 null
     */
    fun getEmailFromToken(token: String): String?

    /**
     * Access Token의 만료 시간(초)을 반환합니다.
     */
    fun getAccessTokenExpirationSeconds(): Long

    /**
     * Refresh Token의 만료 시간(초)을 반환합니다.
     */
    fun getRefreshTokenExpirationSeconds(): Long

    /**
     * Refresh Token 문자열을 해시합니다.
     * Redis 저장 시 원본 대신 해시값을 사용합니다.
     *
     * @param rawToken 원본 Refresh Token 문자열
     * @return 해시된 문자열
     */
    fun hashRefreshToken(rawToken: String): String
}
