# Phase 04~05: 어댑터 & 웹 계층 구현 가이드

> **전제**: Phase 1~3 완료 (도메인 + 포트 + 서비스 모두 GREEN)
> **원칙**: 테스트가 이미 작성되어 있으므로 구현만 하면 RED → GREEN 전환

---

## 사전 준비: 의존성 추가

### 1. JJWT 라이브러리 추가 (JWT 구현용)

**`gradle/libs.versions.toml`**에 추가:

```toml
[versions]
# 기존 내용 아래에 추가
jjwt = "0.12.6"

[libraries]
# 기존 라이브러리 아래에 추가
jjwt-api = { module = "io.jsonwebtoken:jjwt-api", version.ref = "jjwt" }
jjwt-impl = { module = "io.jsonwebtoken:jjwt-impl", version.ref = "jjwt" }
jjwt-jackson = { module = "io.jsonwebtoken:jjwt-jackson", version.ref = "jjwt" }
```

### 2. `apps/service/build.gradle.kts`에 JJWT 의존성 추가:

```kotlin
// Spring Security 아래에 추가
"implementation"(libs.jjwt.api)
"runtimeOnly"(libs.jjwt.impl)
"runtimeOnly"(libs.jjwt.jackson)
// 테스트에서도 JJWT 필요 (JwtTokenProviderAdapterTest)
"testImplementation"(libs.jjwt.impl)
"testImplementation"(libs.jjwt.jackson)
```

### 3. `gradle/libs.versions.toml`에 BouncyCastle 추가 (Argon2 런타임 의존성):

```toml
[versions]
bouncycastle = "1.79"

[libraries]
bouncycastle = { module = "org.bouncycastle:bcprov-jdk18on", version.ref = "bouncycastle" }
```

> **주의**: `Argon2PasswordEncoder`는 내부적으로 BouncyCastle을 사용하지만
> `spring-boot-starter-security`가 transitive로 가져오지 않으므로 명시적으로 추가 필요.

### 4. `modules/domains/user/build.gradle.kts`에 의존성 추가:

Argon2PasswordEncoderAdapter + RedisRefreshTokenCacheAdapter가 user 모듈에 있으므로:

```kotlin
// Spring 아래에 추가
"implementation"(libs.spring.boot.starter.data.redis)   // RedisRefreshTokenCacheAdapter용
"implementation"(libs.spring.boot.starter.security)      // Argon2PasswordEncoderAdapter용
"implementation"(libs.bouncycastle)                      // Argon2 런타임 의존성
```

> **주의**: `spring-boot-starter-security`는 이미 `libs.versions.toml`에 정의되어 있음.
> user 모듈의 도메인 레이어는 Spring-free지만, adapter 레이어에서는 Spring 사용 가능.

---

## 4.1 Argon2PasswordEncoderAdapter 구현 ✅ 완료

**난이도**: 쉬움 | **테스트**: 4개 GREEN | **예상 시간**: 10분

### 파일 위치

```
modules/domains/user/src/main/kotlin/com/template/user/adapter/output/security/Argon2PasswordEncoderAdapter.kt
```

### 테스트가 기대하는 것

| 테스트 | 검증 내용 |
|--------|-----------|
| `SEC-01 - Argon2id 형식으로 해싱` | `encode()` 결과가 `$argon2id$`로 시작 |
| `SEC-01 - 매번 다른 해시` | 같은 비밀번호 → 다른 해시 (salt) |
| `올바른 비밀번호 일치` | `matches(raw, encoded)` = true |
| `틀린 비밀번호 불일치` | `matches(wrong, encoded)` = false |

### 구현 가이드

```kotlin
import com.template.user.application.port.output.PasswordEncoderPort
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.stereotype.Component

@Component
class Argon2PasswordEncoderAdapter : PasswordEncoderPort {

    // Spring Security의 Argon2PasswordEncoder 사용
    // 파라미터: saltLength, hashLength, parallelism, memory(KB), iterations
    private val encoder = Argon2PasswordEncoder(16, 32, 1, 65536, 3)

    override fun encode(rawPassword: String): String {
        return encoder.encode(rawPassword)
    }

    override fun matches(rawPassword: String, encodedPassword: String): Boolean {
        return encoder.matches(rawPassword, encodedPassword)
    }
}
```

### 핵심 포인트

- `Argon2PasswordEncoder`가 모든 걸 처리해줌 (salt 자동 생성, `$argon2id$` 형식 출력)
- `encode()` 결과는 `$argon2id$v=19$m=65536,t=3,p=1$<salt>$<hash>` 형식
- `HashedPassword.of()`가 이 형식을 검증하므로 호환됨
- **주의**: `HashedPassword`의 `of()` 검증과 출력 형식이 맞는지 확인!

### 테스트 실행

```bash
./gradlew :modules:domains:user:test --tests "*Argon2PasswordEncoderAdapterTest*"
```

---

## 4.2 JwtTokenProviderAdapter 구현

**난이도**: 중간 | **테스트**: 8개 RED | **예상 시간**: 30~40분

### 파일 위치

```
apps/service/src/main/kotlin/com/template/service/config/security/JwtTokenProviderAdapter.kt
```

### 테스트가 기대하는 것

| 테스트 | 검증 내용 |
|--------|-----------|
| `유효한 JWT 생성` | 3개 파트(header.payload.signature) |
| `클레임 포함` | userId, email, role 추출 가능 |
| `userId 추출` | `validateAndGetUserId()` 정상 동작 |
| `SEC-09 - 만료 토큰` | 만료된 토큰 → null 반환 |
| `SEC-10 - 조작된 서명` | 서명 변조 → null 반환 |
| `SEC-11 - None 알고리즘` | alg=none → null 반환 |
| `SHA-256 해시` | 64자 hex 문자열 |
| `동일 해시` | 같은 입력 → 같은 출력 |

### 사전 결정: RSA vs HMAC

테스트가 `JwtTokenProviderAdapter()`를 **파라미터 없이** 생성하므로,
키를 내부에서 생성하거나 HMAC 시크릿을 사용해야 해요.

**옵션 A: HMAC (HS256)** — 테스트 통과에 집중, 단순함
**옵션 B: RSA (RS256)** — 스펙대로, 생성자에서 키 쌍 생성

> 테스트의 `createExpiredToken()`이 `"alg":"RS256"` 헤더를 사용하지만
> fake signature로 만들어서 어차피 서명 검증 실패로 null 반환.
> 실제로는 HMAC도 RS256도 모든 테스트를 통과할 수 있음.

**권장: HMAC (HS256)** — 단순하고 테스트 통과 보장. 나중에 RS256 전환 가능.

### 구현 가이드

```kotlin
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

@Component
class JwtTokenProviderAdapter : TokenProviderPort {

    // TODO: 실제 운영에서는 application.yml에서 주입받아야 함
    private val accessTokenExpirationSeconds: Long = 1800L       // 30분
    private val refreshTokenExpirationSeconds: Long = 1209600L   // 14일

    // HMAC 비밀 키 (최소 256비트 = 32바이트)
    // TODO: 운영에서는 환경변수나 설정에서 주입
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
            .subject(userId.value.toString())        // sub = userId
            .claim("email", email)                   // custom claim
            .claim("role", role.name)                // custom claim
            .issuedAt(Date.from(now))                // JJWT는 Date만 받으므로 변환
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
```

### 핵심 포인트

- **JJWT 0.12.x API**: `Jwts.builder()`, `Jwts.parser().verifyWith(key).build().parseSignedClaims()`
- **SEC-09**: 만료 토큰 → `ExpiredJwtException` → catch → null
- **SEC-10**: 서명 변조 → `SignatureException` → catch → null
- **SEC-11**: None 알고리즘 → `UnsupportedJwtException` → catch → null
- **SHA-256 해시**: `MessageDigest` 사용, hex 문자열 64자 (256bit / 4 = 64 hex chars)
- `claims.subject`에 `userId.value.toString()` (Long → String) 저장

### 리팩토링 힌트

claims 파싱이 3번 중복됨 → `private fun parseClaims(token: String): Claims?` 헬퍼 추출 가능

### 테스트 실행

```bash
./gradlew :apps:service:test --tests "*JwtTokenProviderAdapterTest*"
```

---

## 4.3 RedisRefreshTokenCacheAdapter 구현

**난이도**: 중간 | **테스트**: 통합 테스트 필요 | **예상 시간**: 30분

### 파일 위치

```
modules/domains/user/src/main/kotlin/com/template/user/adapter/output/cache/RedisRefreshTokenCacheAdapter.kt
```

### Redis Key 설계

```
refresh_token:hash:{tokenHash}     → RefreshToken JSON (TTL 설정)
refresh_token:user:{userId}        → Set<tokenHash> (사용자별 인덱스)
```

### 구현 가이드

```kotlin
import com.fasterxml.jackson.databind.ObjectMapper
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.domain.model.RefreshToken
import com.template.user.domain.model.RefreshTokenId
import com.template.user.domain.vo.UserId
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import java.util.concurrent.TimeUnit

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
        val json = objectMapper.writeValueAsString(refreshToken)
        val ttl = refreshToken.ttlSeconds()

        // 1. 토큰 해시 → JSON 저장 (TTL 설정)
        redisTemplate.opsForValue().set(hashKey, json, ttl, TimeUnit.SECONDS)

        // 2. 사용자별 인덱스에 해시 추가
        redisTemplate.opsForSet().add(userKey, refreshToken.tokenHash)
        // 인덱스도 같은 TTL 설정 (최소한 토큰과 같은 기간)
        redisTemplate.expire(userKey, ttl, TimeUnit.SECONDS)
    }

    override fun findById(id: RefreshTokenId): RefreshToken? {
        // ID 기반 조회는 Redis에서 직접 지원하지 않음
        // 필요 시 별도 인덱스 추가
        return null
    }

    override fun findByTokenHash(tokenHash: String): RefreshToken? {
        val hashKey = TOKEN_HASH_PREFIX + tokenHash
        val json = redisTemplate.opsForValue().get(hashKey) ?: return null
        return objectMapper.readValue(json, RefreshToken::class.java)
    }

    override fun delete(id: RefreshTokenId) {
        // ID 기반 삭제는 직접 지원하지 않음
    }

    override fun deleteByTokenHash(tokenHash: String) {
        val hashKey = TOKEN_HASH_PREFIX + tokenHash

        // 먼저 토큰 정보를 읽어서 사용자 인덱스에서도 제거
        val json = redisTemplate.opsForValue().get(hashKey)
        if (json != null) {
            val token = objectMapper.readValue(json, RefreshToken::class.java)
            val userKey = USER_INDEX_PREFIX + token.userId.value
            redisTemplate.opsForSet().remove(userKey, tokenHash)
        }

        redisTemplate.delete(hashKey)
    }

    override fun deleteAllByUserId(userId: UserId) {
        val userKey = USER_INDEX_PREFIX + userId.value
        val tokenHashes = redisTemplate.opsForSet().members(userKey) ?: return

        // 각 토큰 해시에 대한 키 삭제
        val hashKeys = tokenHashes.map { TOKEN_HASH_PREFIX + it }
        if (hashKeys.isNotEmpty()) {
            redisTemplate.delete(hashKeys)
        }

        // 사용자 인덱스 삭제
        redisTemplate.delete(userKey)
    }

    override fun findAllByUserId(userId: UserId): List<RefreshToken> {
        val userKey = USER_INDEX_PREFIX + userId.value
        val tokenHashes = redisTemplate.opsForSet().members(userKey) ?: return emptyList()

        return tokenHashes.mapNotNull { hash ->
            findByTokenHash(hash)
        }
    }
}
```

### 핵심 포인트

- **StringRedisTemplate** 사용 — 값은 JSON 문자열로 직렬화
- **2중 인덱스**: hash → token JSON + userId → Set<hash>
- **TTL**: `refreshToken.ttlSeconds()` 사용 (남은 시간 기준)
- **deleteAllByUserId**: 사용자 인덱스에서 모든 해시를 가져온 후 일괄 삭제
- **RefreshToken 직렬화 주의**: `data class`이므로 Jackson 자동 직렬/역직렬화 가능.
  단, `RefreshTokenId`와 `UserId`가 `@JvmInline value class`이므로 Jackson 설정 확인 필요.

### Jackson 직렬화 이슈 대응

`@JvmInline value class`는 Jackson에서 자동 언래핑되므로 별도 설정 없이 동작할 수 있음.
만약 역직렬화에 문제가 있으면 커스텀 DTO를 사용:

```kotlin
// Redis 저장용 DTO (value class 문제 회피)
private data class RefreshTokenRedisDto(
    val id: Long,
    val userId: Long,
    val tokenHash: String,
    val deviceInfo: String?,
    val expiresAt: Long,   // epochSecond
    val createdAt: Long,
)
```

### 테스트

Redis 통합 테스트는 TestContainers 사용:
```bash
./gradlew :apps:service:test --tests "*RedisRefreshTokenCacheAdapter*"
```

### 의존성 참고

`RedisRefreshTokenCacheAdapter`는 user 모듈에 있지만, `StringRedisTemplate`은
`spring-boot-starter-data-redis`에서 제공.
apps/service가 infrastructure-redis를 포함하고 있으므로 런타임에는 문제없음.
단, **user 모듈의 build.gradle.kts에 redis 의존성을 추가하거나**,
어댑터를 `infrastructure-redis` 모듈로 이동하는 것을 고려해야 함.

**권장**: `compileOnly`로 추가하거나, 어댑터를 apps/service로 이동

---

## 4.4 application.yml 설정 (참고)

```yaml
# JWT 설정 (나중에 @ConfigurationProperties로 주입)
jwt:
  secret-key: ${JWT_SECRET_KEY:my-super-secret-key-that-is-at-least-32-bytes-long!!}
  access-token-expiration: 1800      # 30분 (초)
  refresh-token-expiration: 1209600  # 14일 (초)
```

> 현재 JwtTokenProviderAdapter는 하드코딩.
> 나중에 `@ConfigurationProperties`로 외부화하는 건 별도 리팩토링.

---

## Phase 5: 웹 계층 (JwtAuthenticationFilter + SecurityConfig)

### 5.1 JwtAuthenticationFilter 구현

**파일**: `apps/service/src/main/kotlin/com/template/service/config/security/JwtAuthenticationFilter.kt`

```kotlin
import com.template.user.application.port.output.TokenProviderPort
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class JwtAuthenticationFilter(
    private val tokenProvider: TokenProviderPort,
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        // 1. Authorization 헤더에서 토큰 추출
        val token = extractToken(request)

        // 2. 토큰이 있으면 검증
        if (token != null) {
            val userId = tokenProvider.validateAndGetUserId(token)
            if (userId != null) {
                val role = tokenProvider.getRoleFromToken(token)
                val email = tokenProvider.getEmailFromToken(token)

                // 3. SecurityContext에 인증 정보 설정
                val authorities = listOfNotNull(
                    role?.toAuthority()?.let { SimpleGrantedAuthority(it) }
                )
                val authentication = UsernamePasswordAuthenticationToken(
                    userId,     // principal
                    null,       // credentials
                    authorities,
                )
                SecurityContextHolder.getContext().authentication = authentication
            }
        }

        // 4. 다음 필터로 전달 (유효하지 않으면 그냥 통과)
        filterChain.doFilter(request, response)
    }

    private fun extractToken(request: HttpServletRequest): String? {
        val header = request.getHeader("Authorization") ?: return null
        return if (header.startsWith("Bearer ")) {
            header.substring(7)
        } else {
            null
        }
    }
}
```

### 5.2 SecurityConfig 구현

**파일**: `apps/service/src/main/kotlin/com/template/service/config/security/SecurityConfig.kt` (새로 생성)

```kotlin
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val jwtAuthenticationFilter: JwtAuthenticationFilter,
) {
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        return http
            .csrf { it.disable() }                    // JWT 사용 → CSRF 불필요
            .sessionManagement {
                it.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            }
            .authorizeHttpRequests {
                it
                    .requestMatchers(
                        "/api/auth/login",
                        "/api/auth/refresh",
                        "/api/auth/register",
                        "/swagger-ui/**",
                        "/v3/api-docs/**",
                        "/actuator/**",
                    ).permitAll()
                    .anyRequest().authenticated()
            }
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter::class.java,
            )
            .build()
    }
}
```

### 5.3 AuthController 엔드포인트 연결

기존 `AuthController`에 UseCase를 주입해서 연결하면 됨.
이건 기존 UserController 패턴 참조.

---

## 구현 체크리스트

### Phase 4 (어댑터)

- [ ] `gradle/libs.versions.toml`에 JJWT 추가
- [ ] `apps/service/build.gradle.kts`에 JJWT 의존성 추가
- [ ] `modules/domains/user/build.gradle.kts`에 spring-security 의존성 추가
- [ ] `Argon2PasswordEncoderAdapter` 구현 → 4 테스트 GREEN
- [ ] `JwtTokenProviderAdapter` 구현 → 8 테스트 GREEN
- [ ] `RedisRefreshTokenCacheAdapter` 구현 → 통합 테스트

### Phase 5 (웹)

- [ ] `JwtAuthenticationFilter` 구현
- [ ] `SecurityConfig` 생성
- [ ] `AuthController` UseCase 연결
- [ ] 통합 테스트 작성 및 통과

---

## 주의사항 & Gotchas

1. **HashedPassword.of() 호환성**: Argon2PasswordEncoder 출력이 `$argon2id$`로 시작하는지 확인.
   Spring Security 5.8+의 Argon2PasswordEncoder는 `$argon2id$` 형식을 사용.

2. **JJWT 0.12.x API 변경**: 이전 버전(0.11.x)과 API가 다름.
   - `Jwts.parserBuilder()` → `Jwts.parser()`
   - `setSigningKey()` → `verifyWith()`
   - `parseClaimsJws()` → `parseSignedClaims()`

3. **value class Jackson 직렬화**: `UserId`, `RefreshTokenId`가 inline class.
   Jackson은 자동 언래핑하므로 JSON에는 `Long` 값으로 저장됨.
   역직렬화 시 `@JsonCreator` 또는 커스텀 DTO가 필요할 수 있음.

4. **테스트에서 JwtTokenProviderAdapter()**: 파라미터 없이 생성됨.
   secretKey를 하드코딩하거나 내부에서 생성해야 함.
   나중에 `@ConfigurationProperties`로 리팩토링.

5. **Redis 어댑터 모듈 위치**: 현재 user 모듈에 있지만,
   `StringRedisTemplate`은 `spring-boot-starter-data-redis` 의존성 필요.
   user 모듈에 redis 의존성을 추가하거나, 어댑터를 apps/service로 이동 고려.
