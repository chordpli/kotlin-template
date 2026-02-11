package com.template.service.config.security

import com.template.user.application.port.output.TokenProviderPort
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserRole
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Component
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.Date
import javax.crypto.SecretKey


/**
 * JJWT 기반 JWT 토큰 제공자 어댑터.
 *
 * TODO: 구현해야 할 내용:
 * 1. RSA 키 쌍 로딩 (환경변수 JWT_PRIVATE_KEY / JWT_PUBLIC_KEY)
 * 2. generateAccessToken(): RS256 서명, claims에 userId/email/role 포함
 *    - 만료: 30분 (설정 가능)
 * 3. generateRefreshToken(): SecureRandom 기반 랜덤 문자열 생성
 * 4. validateAndGetUserId(): 서명 검증 → userId 추출
 *    - SEC-09 (만료된 토큰), SEC-10 (조작된 서명), SEC-11 (None 알고리즘) 방어
 * 5. hashRefreshToken(): SHA-256 해시
 *
 * 참고: application.yml에서 만료 시간 설정 읽기
 *   jwt.access-token-expiration: 1800
 *   jwt.refresh-token-expiration: 1209600
 */
@Component
class JwtTokenProviderAdapter : TokenProviderPort {

    private val accessTokenExpirationSeconds: Long = 1800L       // 30분
    private val refreshTokenExpirationSeconds: Long = 1209600L   // 14일

    private val secretKey: SecretKey = Keys.hmacShaKeyFor(
        "my-super-secret-key-that-is-at-least-32-bytes-long!!".toByteArray()
    )

    private val secureRandom = SecureRandom()

    override fun generateAccessToken(
        userId: UserId,
        email: String,
        role: UserRole,
    ): String {
        val now = Instant.now()
        val expiry = now.plusSeconds(accessTokenExpirationSeconds)

        return Jwts.builder()
            .subject(userId.value.toString())
            .claim("email", email)
            .claim("role", role.name)
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .signWith(secretKey)
            .compact()
    }

    override fun generateRefreshToken(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    override fun validateAndGetUserId(token: String): UserId? {
        return try {
            val claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .payload

            val userIdValue = claims.subject?.toLongOrNull() ?: return null
            UserId.from(userIdValue)
        } catch (e: Exception) {
            null  // 만료, 서명 오류, None 알고리즘 등 모든 예외 → null
        }
    }

    override fun getRoleFromToken(token: String): UserRole? {
        return try {
            val claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .payload

            val roleName = claims.get("role", String::class.java) ?: return null
            UserRole.valueOf(roleName)
        } catch (e: Exception) {
            null
        }
    }

    override fun getEmailFromToken(token: String): String? {
        return try {
            val claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .payload

            claims.get("email", String::class.java)
        } catch (e: Exception) {
            null
        }
    }

    override fun getAccessTokenExpirationSeconds(): Long = accessTokenExpirationSeconds

    override fun getRefreshTokenExpirationSeconds(): Long = refreshTokenExpirationSeconds

    override fun hashRefreshToken(rawToken: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(rawToken.toByteArray())
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}
