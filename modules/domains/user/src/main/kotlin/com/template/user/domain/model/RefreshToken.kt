package com.template.user.domain.model

import com.template.common.id.TsidGenerator
import com.template.core.domain.model.SingleValueObject
import com.template.user.domain.vo.UserId
import java.time.Instant

/**
 * Refresh Token 식별자.
 */
@JvmInline
value class RefreshTokenId(
    override val value: Long,
) : SingleValueObject<Long> {
    companion object {
        fun generate(): RefreshTokenId = RefreshTokenId(TsidGenerator.generate())

        fun from(value: Long): RefreshTokenId = RefreshTokenId(value)
    }

    override fun toString(): String = value.toString()
}

/**
 * Refresh Token 도메인 모델.
 *
 * Redis에 저장되며 Token Rotation 시 폐기 후 재발급됩니다.
 * AggregateRoot가 아닌 단순 도메인 모델입니다.
 */
data class RefreshToken(
    val id: RefreshTokenId,
    val userId: UserId,
    val tokenHash: String,
    val deviceInfo: String?,
    val expiresAt: Instant,
    val createdAt: Instant,
) {
    companion object {
        /**
         * 새 Refresh Token을 생성합니다.
         */
        fun create(
            userId: UserId,
            tokenHash: String,
            deviceInfo: String?,
            expiresAt: Instant,
        ): RefreshToken =
            RefreshToken(
                id = RefreshTokenId.generate(),
                userId = userId,
                tokenHash = tokenHash,
                deviceInfo = deviceInfo,
                expiresAt = expiresAt,
                createdAt = Instant.now(),
            )

        /**
         * Token Rotation: 기존 토큰을 폐기하고 새 토큰을 생성합니다.
         */
        fun rotateFrom(
            previous: RefreshToken,
            newTokenHash: String,
            newExpiresAt: Instant,
        ): RefreshToken =
            RefreshToken(
                id = RefreshTokenId.generate(),
                userId = previous.userId,
                tokenHash = newTokenHash,
                deviceInfo = previous.deviceInfo,
                expiresAt = newExpiresAt,
                createdAt = Instant.now(),
            )
    }

    /**
     * 토큰이 만료되었는지 확인합니다.
     */
    fun isExpired(): Boolean = Instant.now().isAfter(expiresAt)

    /**
     * Redis TTL (초 단위)을 계산합니다.
     */
    fun ttlSeconds(): Long {
        val remaining = expiresAt.epochSecond - Instant.now().epochSecond
        return if (remaining > 0) remaining else 0
    }
}
