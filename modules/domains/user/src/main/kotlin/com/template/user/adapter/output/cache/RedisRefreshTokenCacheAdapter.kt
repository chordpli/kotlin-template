package com.template.user.adapter.output.cache

import com.fasterxml.jackson.databind.ObjectMapper
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.domain.model.RefreshToken
import com.template.user.domain.model.RefreshTokenId
import com.template.user.domain.vo.UserId
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Redis 기반 Refresh Token 캐시 어댑터.
 *
 * Redis Key 설계:
 * - 토큰 해시 기반: "refresh_token:hash:{tokenHash}" → RefreshTokenRedisDto JSON
 * - 사용자별 인덱스: "refresh_token:user:{userId}" → Set<tokenHash>
 *
 * @JvmInline value class (RefreshTokenId, UserId) Jackson 역직렬화 이슈를 회피하기 위해
 * RefreshTokenRedisDto를 중간 변환 계층으로 사용합니다.
 */
@Component
class RedisRefreshTokenCacheAdapter(
    private val redisTemplate: StringRedisTemplate,
    private val objectMapper: ObjectMapper,
) : RefreshTokenCachePort {

    companion object {
        private const val TOKEN_HASH_PREFIX = "refresh_token:hash:"
        private const val USER_INDEX_PREFIX = "refresh_token:user:"
    }

    override fun save(refreshToken: RefreshToken) {
        val hashKey = TOKEN_HASH_PREFIX + refreshToken.tokenHash
        val userKey = USER_INDEX_PREFIX + refreshToken.userId.value
        val dto = RefreshTokenRedisDto.from(refreshToken)
        val json = objectMapper.writeValueAsString(dto)
        val ttl = refreshToken.ttlSeconds()

        redisTemplate.opsForValue().set(hashKey, json, ttl, TimeUnit.SECONDS)

        redisTemplate.opsForSet().add(userKey, refreshToken.tokenHash)
        redisTemplate.expire(userKey, ttl, TimeUnit.SECONDS)
    }

    override fun findById(id: RefreshTokenId): RefreshToken? {
        // Redis에서 ID 기반 인덱스를 관리하지 않으므로 지원하지 않음
        return null
    }

    override fun findByTokenHash(tokenHash: String): RefreshToken? {
        val hashKey = TOKEN_HASH_PREFIX + tokenHash
        val json = redisTemplate.opsForValue().get(hashKey) ?: return null
        val dto = objectMapper.readValue(json, RefreshTokenRedisDto::class.java)
        return dto.toDomain()
    }

    override fun delete(id: RefreshTokenId) {
        // Redis에서 ID 기반 인덱스를 관리하지 않으므로 지원하지 않음
    }

    override fun deleteByTokenHash(tokenHash: String) {
        val hashKey = TOKEN_HASH_PREFIX + tokenHash

        val json = redisTemplate.opsForValue().get(hashKey)
        if (json != null) {
            val dto = objectMapper.readValue(json, RefreshTokenRedisDto::class.java)
            val userKey = USER_INDEX_PREFIX + dto.userId
            redisTemplate.opsForSet().remove(userKey, tokenHash)
        }

        redisTemplate.delete(hashKey)
    }

    override fun deleteAllByUserId(userId: UserId) {
        val userKey = USER_INDEX_PREFIX + userId.value
        val tokenHashes = redisTemplate.opsForSet().members(userKey) ?: return

        val hashKeys = tokenHashes.map { TOKEN_HASH_PREFIX + it }
        if (hashKeys.isNotEmpty()) {
            redisTemplate.delete(hashKeys)
        }

        redisTemplate.delete(userKey)
    }

    override fun findAllByUserId(userId: UserId): List<RefreshToken> {
        val userKey = USER_INDEX_PREFIX + userId.value
        val tokenHashes = redisTemplate.opsForSet().members(userKey) ?: return emptyList()

        return tokenHashes.mapNotNull { hash ->
            findByTokenHash(hash)
        }
    }

    /**
     * Redis 저장용 DTO.
     *
     * @JvmInline value class (RefreshTokenId, UserId)는 Jackson 역직렬화 시
     * 생성자 매핑 문제가 발생할 수 있으므로 primitive 타입으로 변환하여 저장합니다.
     */
    private data class RefreshTokenRedisDto(
        val id: Long,
        val userId: Long,
        val tokenHash: String,
        val deviceInfo: String?,
        val expiresAt: Long,
        val createdAt: Long,
    ) {
        companion object {
            fun from(token: RefreshToken): RefreshTokenRedisDto =
                RefreshTokenRedisDto(
                    id = token.id.value,
                    userId = token.userId.value,
                    tokenHash = token.tokenHash,
                    deviceInfo = token.deviceInfo,
                    expiresAt = token.expiresAt.epochSecond,
                    createdAt = token.createdAt.epochSecond,
                )
        }

        fun toDomain(): RefreshToken =
            RefreshToken(
                id = RefreshTokenId.from(id),
                userId = UserId.from(userId),
                tokenHash = tokenHash,
                deviceInfo = deviceInfo,
                expiresAt = Instant.ofEpochSecond(expiresAt),
                createdAt = Instant.ofEpochSecond(createdAt),
            )
    }
}
