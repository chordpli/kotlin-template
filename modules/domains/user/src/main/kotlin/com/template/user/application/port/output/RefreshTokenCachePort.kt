package com.template.user.application.port.output

import com.template.user.domain.model.RefreshToken
import com.template.user.domain.model.RefreshTokenId
import com.template.user.domain.vo.UserId

/**
 * Refresh Token 캐시 아웃풋 포트.
 *
 * Redis에 Refresh Token을 저장/조회/삭제합니다.
 * Token Rotation 시 기존 토큰 삭제 + 새 토큰 저장을 보장합니다.
 */
interface RefreshTokenCachePort {
    /**
     * Refresh Token을 저장합니다.
     * TTL은 RefreshToken의 expiresAt 기준으로 자동 설정됩니다.
     */
    fun save(refreshToken: RefreshToken)

    /**
     * ID로 Refresh Token을 조회합니다.
     */
    fun findById(id: RefreshTokenId): RefreshToken?

    /**
     * 토큰 해시로 Refresh Token을 조회합니다.
     */
    fun findByTokenHash(tokenHash: String): RefreshToken?

    /**
     * ID로 Refresh Token을 삭제합니다.
     */
    fun delete(id: RefreshTokenId)

    /**
     * 토큰 해시로 Refresh Token을 삭제합니다.
     */
    fun deleteByTokenHash(tokenHash: String)

    /**
     * 사용자의 모든 Refresh Token을 삭제합니다 (전체 로그아웃).
     */
    fun deleteAllByUserId(userId: UserId)

    /**
     * 사용자의 모든 Refresh Token을 조회합니다.
     */
    fun findAllByUserId(userId: UserId): List<RefreshToken>
}
