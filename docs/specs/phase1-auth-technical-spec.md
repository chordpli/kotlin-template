# Phase 1: Member C - Identity & Auth Service 기술 명세서

> **Version**: 1.0.0
> **Last Updated**: 2026-01-20
> **Author**: Member C (The Gatekeeper)
> **Status**: Draft

---

## 목차

1. [개요](#1-개요)
2. [시스템 아키텍처](#2-시스템-아키텍처)
3. [도메인 모델 상세](#3-도메인-모델-상세)
4. [Use Cases 상세](#4-use-cases-상세)
5. [API 명세](#5-api-명세)
6. [보안 설계](#6-보안-설계)
7. [인프라스트럭처 설계](#7-인프라스트럭처-설계)
8. [에러 코드 체계](#8-에러-코드-체계)
9. [구현 로드맵](#9-구현-로드맵)
10. [Definition of Done](#10-definition-of-done)

---

## 1. 개요

### 1.1 목표

**"보안성과 성능을 모두 잡은 시스템의 관문"**

Phase 1에서 Member C는 Virtual Banking Core의 **인증(Authentication)** 시스템을 구축해요. 모든 API 요청의 최전방에서 "누구인가"를 증명하고, 시스템 내 하위 서비스들에게 인증된 사용자 컨텍스트를 제공하는 것이 핵심 역할이에요.

### 1.2 비즈니스 가치

| 가치 | 설명 |
|------|------|
| **보안성 (Security)** | 모든 API 요청은 인증된 사용자만 수행 가능하며, 비밀번호 등 민감 정보는 DB 관리자도 볼 수 없도록 암호화해요 |
| **준법 감시 (Compliance)** | 금융 서비스 필수 요건인 KYC를 위해 사용자 신원 정보를 무결하게 관리하고, PII는 암호화 보관해요 |
| **확장성 (Stateless)** | 세션 서버 없이 토큰 기반으로 인증을 처리하여, 트래픽 폭주 시에도 수평 확장이 가능해요 |

### 1.3 Phase 1 범위

> "분산 환경을 논하기 전에, 단일 서비스 내에서 금융 도메인 규칙을 100% 준수하는 로직을 완성한다."

**포함 범위 (In Scope)**:
- 회원가입 (이메일/비밀번호 기반)
- 로그인 및 JWT 발급
- 토큰 갱신 (Refresh Token Rotation)
- 로그아웃
- PII 암호화 및 마스킹
- 인증 필터 (Security Filter)

**제외 범위 (Out of Scope)**:
- 소셜 로그인 (OAuth2) → Phase 2+
- 2FA (Two-Factor Authentication) → Phase 2+
- FDS (이상 거래 탐지) → Phase 3
- 분산 트레이싱 → Phase 2

---

## 2. 시스템 아키텍처

### 2.1 전체 시스템 컨텍스트

```
┌─────────────────────────────────────────────────────────────────────────┐
│                              Client (Mobile/Web)                         │
└─────────────────────────────────────────────────────────────────────────┘
                                      │
                                      ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                          API Gateway (Phase 2)                          │
│                    ┌─────────────────────────────┐                      │
│                    │    Authentication Filter    │ ◄── JWT 검증          │
│                    │    (SecurityFilterChain)   │                       │
│                    └─────────────────────────────┘                      │
└─────────────────────────────────────────────────────────────────────────┘
                                      │
                    ┌─────────────────┼─────────────────┐
                    ▼                 ▼                 ▼
          ┌─────────────────┐ ┌─────────────────┐ ┌─────────────────┐
          │  Auth Service   │ │ Ledger Service  │ │Transfer Service │
          │   (Member C)    │ │   (Member A)    │ │   (Member B)    │
          │                 │ │                 │ │                 │
          │ • 회원가입      │ │ • 계좌 관리     │ │ • 이체 처리     │
          │ • 로그인        │ │ • 원장 기록     │ │ • 멱등성 보장   │
          │ • 토큰 관리     │ │ • 복식부기      │ │ • 트랜잭션      │
          └────────┬────────┘ └─────────────────┘ └─────────────────┘
                   │
          ┌────────┴────────┐
          ▼                 ▼
    ┌───────────┐     ┌───────────┐
    │ PostgreSQL│     │   Redis   │
    │ (Users)   │     │ (Tokens)  │
    └───────────┘     └───────────┘
```

### 2.2 모듈 구조 (User 도메인 확장)

기존 `user` 모듈을 확장하여 인증 기능을 추가해요. 별도 모듈 분리는 Phase 2에서 필요 시 진행해요.

```
modules/domains/user/
├── src/main/kotlin/com/template/user/
│   ├── domain/
│   │   ├── model/
│   │   │   └── User.kt                    # 기존 + credential 필드 추가
│   │   ├── vo/
│   │   │   ├── UserId.kt                  # 기존
│   │   │   ├── Email.kt                   # 기존
│   │   │   ├── UserName.kt                # 기존
│   │   │   ├── UserStatus.kt              # 기존
│   │   │   ├── HashedPassword.kt          # 🆕 Argon2 해시
│   │   │   ├── EncryptedPII.kt            # 🆕 AES 암호화된 값
│   │   │   └── UserRole.kt                # 🆕 권한 (USER, ADMIN)
│   │   ├── event/
│   │   │   ├── UserEvent.kt               # 기존
│   │   │   ├── UserLoggedInEvent.kt       # 🆕 로그인 이벤트
│   │   │   └── UserLoggedOutEvent.kt      # 🆕 로그아웃 이벤트
│   │   └── error/
│   │       ├── UserError.kt               # 기존
│   │       └── AuthError.kt               # 🆕 인증 에러
│   │
│   ├── application/
│   │   ├── port/
│   │   │   ├── input/
│   │   │   │   ├── CreateUserUseCase.kt       # 기존
│   │   │   │   ├── AuthenticateUseCase.kt     # 🆕 로그인
│   │   │   │   ├── RefreshTokenUseCase.kt     # 🆕 토큰 갱신
│   │   │   │   └── LogoutUseCase.kt           # 🆕 로그아웃
│   │   │   └── output/
│   │   │       ├── UserRepositoryPort.kt      # 기존
│   │   │       ├── PasswordEncoderPort.kt     # 🆕 비밀번호 암호화 추상화
│   │   │       ├── TokenProviderPort.kt       # 🆕 JWT 생성/검증 추상화
│   │   │       └── RefreshTokenCachePort.kt   # 🆕 Redis 추상화
│   │   ├── service/
│   │   │   ├── AbstractUserCommandService.kt  # 기존
│   │   │   ├── CreateUserService.kt           # 기존 (회원가입 로직 확장)
│   │   │   ├── AuthenticateService.kt         # 🆕 로그인 서비스
│   │   │   ├── RefreshTokenService.kt         # 🆕 토큰 갱신 서비스
│   │   │   └── LogoutService.kt               # 🆕 로그아웃 서비스
│   │   └── dto/
│   │       ├── UserDto.kt                     # 기존
│   │       └── AuthDto.kt                     # 🆕 인증 관련 DTO
│   │
│   └── adapter/
│       ├── output/persistence/
│       │   ├── UserJpaEntity.kt           # 기존 + passwordHash 컬럼 추가
│       │   └── UserMapper.kt              # 기존 확장
│       └── output/security/               # 🆕 보안 어댑터
│           ├── Argon2PasswordEncoderAdapter.kt
│           ├── JwtTokenProviderAdapter.kt
│           └── RedisRefreshTokenCacheAdapter.kt
│
└── src/test/kotlin/com/template/user/
    ├── domain/
    │   ├── vo/HashedPasswordTest.kt       # 🆕
    │   └── model/UserAuthTest.kt          # 🆕 인증 관련 도메인 테스트
    └── application/service/
        ├── AuthenticateServiceTest.kt     # 🆕
        └── RefreshTokenServiceTest.kt     # 🆕
```

### 2.3 의존성 다이어그램

```
┌─────────────────────────────────────────────────────────────────────┐
│                        apps/service                                  │
│  ┌─────────────────────────────────────────────────────────────┐   │
│  │               AuthController (REST Adapter)                  │   │
│  │    POST /api/v1/users/register                               │   │
│  │    POST /api/v1/auth/login                                   │   │
│  │    POST /api/v1/auth/refresh                                 │   │
│  │    POST /api/v1/auth/logout                                  │   │
│  └─────────────────────────────────────────────────────────────┘   │
│                              │                                       │
│                              ▼                                       │
│  ┌─────────────────────────────────────────────────────────────┐   │
│  │               SecurityConfig (Spring Security)               │   │
│  │    • JwtAuthenticationFilter                                 │   │
│  │    • SecurityFilterChain                                     │   │
│  └─────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│                     modules/domains/user                             │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                   Application Layer                           │  │
│  │  ┌──────────────┐ ┌──────────────┐ ┌──────────────┐          │  │
│  │  │Authenticate  │ │RefreshToken  │ │  Logout      │          │  │
│  │  │   Service    │ │   Service    │ │  Service     │          │  │
│  │  └──────┬───────┘ └──────┬───────┘ └──────┬───────┘          │  │
│  │         │                │                │                   │  │
│  │         └────────────────┼────────────────┘                   │  │
│  │                          ▼                                    │  │
│  │  ┌──────────────────────────────────────────────────────┐    │  │
│  │  │                    Output Ports                       │    │  │
│  │  │  • UserRepositoryPort                                 │    │  │
│  │  │  • PasswordEncoderPort                                │    │  │
│  │  │  • TokenProviderPort                                  │    │  │
│  │  │  • RefreshTokenCachePort                              │    │  │
│  │  └──────────────────────────────────────────────────────┘    │  │
│  └──────────────────────────────────────────────────────────────┘  │
│                              │                                       │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                    Adapter Layer                              │  │
│  │  ┌────────────────┐ ┌────────────────┐ ┌────────────────┐    │  │
│  │  │UserRepository  │ │Argon2Password  │ │JwtTokenProvider│    │  │
│  │  │   Adapter      │ │EncoderAdapter  │ │   Adapter      │    │  │
│  │  └───────┬────────┘ └────────────────┘ └────────────────┘    │  │
│  │          │                                                    │  │
│  │  ┌───────┴────────┐                   ┌────────────────┐     │  │
│  │  │UserJpaEntity   │                   │RedisRefreshToken│    │  │
│  │  │UserJpaRepository│                   │  CacheAdapter  │    │  │
│  │  └────────────────┘                   └────────────────┘     │  │
│  └──────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────┘
                    │                              │
                    ▼                              ▼
            ┌───────────┐                  ┌───────────┐
            │ PostgreSQL│                  │   Redis   │
            └───────────┘                  └───────────┘
```

---

## 3. 도메인 모델 상세

### 3.1 User 엔티티 확장

기존 User 엔티티에 인증 관련 필드를 추가해요.

```kotlin
/**
 * 사용자 애그리거트 루트 (인증 기능 확장)
 */
class User private constructor(
    override val id: UserId,
    private var _email: Email,
    private var _name: UserName,
    private var _passwordHash: HashedPassword,      // 🆕 비밀번호 해시
    private var _role: UserRole,                    // 🆕 권한
    private var _status: UserStatus,
    private var _lastLoginAt: Instant?,
    private var _failedLoginAttempts: Int,          // 🆕 로그인 실패 횟수
    private var _lockedUntil: Instant?,             // 🆕 잠금 해제 시간
    val createdAt: Instant,
) : AbstractAggregateRoot<UserId>() {

    // Public Getters
    val email: Email get() = _email
    val name: UserName get() = _name
    val passwordHash: HashedPassword get() = _passwordHash
    val role: UserRole get() = _role
    val status: UserStatus get() = _status
    val lastLoginAt: Instant? get() = _lastLoginAt
    val failedLoginAttempts: Int get() = _failedLoginAttempts
    val lockedUntil: Instant? get() = _lockedUntil

    companion object {
        private const val MAX_FAILED_ATTEMPTS = 5
        private val LOCK_DURATION = Duration.ofMinutes(30)

        /**
         * 새 사용자 생성 (회원가입)
         */
        fun create(
            email: Email,
            name: UserName,
            passwordHash: HashedPassword,
            role: UserRole = UserRole.USER,
        ): User {
            val user = User(
                id = UserId.generate(),
                _email = email,
                _name = name,
                _passwordHash = passwordHash,
                _role = role,
                _status = UserStatus.PENDING_VERIFICATION,
                _lastLoginAt = null,
                _failedLoginAttempts = 0,
                _lockedUntil = null,
                createdAt = Instant.now(),
            )

            user.registerEvent(
                UserCreatedEvent(
                    userId = user.id,
                    email = email,
                    firstName = name.firstName,
                    lastName = name.lastName,
                )
            )

            return user
        }

        /**
         * DB에서 복원 (이벤트 발행 안 함)
         */
        fun reconstitute(
            id: UserId,
            email: Email,
            name: UserName,
            passwordHash: HashedPassword,
            role: UserRole,
            status: UserStatus,
            lastLoginAt: Instant?,
            failedLoginAttempts: Int,
            lockedUntil: Instant?,
            createdAt: Instant,
        ): User = User(
            id = id,
            _email = email,
            _name = name,
            _passwordHash = passwordHash,
            _role = role,
            _status = status,
            _lastLoginAt = lastLoginAt,
            _failedLoginAttempts = failedLoginAttempts,
            _lockedUntil = lockedUntil,
            createdAt = createdAt,
        )
    }

    /**
     * 로그인 성공 기록
     */
    fun recordLoginSuccess(): Result<User, AuthError> {
        if (!canLogin()) {
            return Result.failure(createCannotLoginError())
        }

        _lastLoginAt = Instant.now()
        _failedLoginAttempts = 0
        _lockedUntil = null

        registerEvent(UserLoggedInEvent(userId = id, loginAt = _lastLoginAt!!))

        return Result.success(this)
    }

    /**
     * 로그인 실패 기록
     */
    fun recordLoginFailure(): Result<User, AuthError> {
        _failedLoginAttempts++

        if (_failedLoginAttempts >= MAX_FAILED_ATTEMPTS) {
            _lockedUntil = Instant.now().plus(LOCK_DURATION)
            _status = UserStatus.LOCKED

            registerEvent(
                UserLockedEvent(
                    userId = id,
                    lockedUntil = _lockedUntil!!,
                    reason = "Maximum login attempts exceeded",
                )
            )
        }

        return Result.success(this)
    }

    /**
     * 로그인 가능 여부 확인
     */
    fun canLogin(): Boolean {
        if (_status != UserStatus.ACTIVE && _status != UserStatus.PENDING_VERIFICATION) {
            return false
        }

        if (_lockedUntil != null && Instant.now().isBefore(_lockedUntil)) {
            return false
        }

        // 잠금 시간이 지났으면 자동 해제
        if (_lockedUntil != null && Instant.now().isAfter(_lockedUntil)) {
            _lockedUntil = null
            _failedLoginAttempts = 0
            if (_status == UserStatus.LOCKED) {
                _status = UserStatus.ACTIVE
            }
        }

        return true
    }

    /**
     * 비밀번호 변경
     */
    fun changePassword(newPasswordHash: HashedPassword): Result<User, AuthError> {
        _passwordHash = newPasswordHash
        registerEvent(UserPasswordChangedEvent(userId = id))
        return Result.success(this)
    }

    private fun createCannotLoginError(): AuthError {
        return when {
            _status == UserStatus.DELETED -> AuthError.AccountDeleted(id)
            _status == UserStatus.SUSPENDED -> AuthError.AccountSuspended(id)
            _status == UserStatus.LOCKED -> AuthError.AccountLocked(id, _lockedUntil!!)
            _lockedUntil != null -> AuthError.AccountLocked(id, _lockedUntil!!)
            else -> AuthError.InvalidCredentials
        }
    }
}
```

### 3.2 Value Objects

#### 3.2.1 HashedPassword

```kotlin
/**
 * Argon2id로 해싱된 비밀번호
 *
 * 형식: $argon2id$v=19$m=65536,t=3,p=4$...
 */
@JvmInline
value class HashedPassword(val value: String) {
    init {
        require(value.startsWith("\$argon2id\$") || value.startsWith("\$2a\$")) {
            "Invalid password hash format"
        }
    }

    companion object {
        /**
         * 테스트용 더미 해시 생성 (실제로는 PasswordEncoderPort 사용)
         */
        fun dummy(): HashedPassword = HashedPassword(
            "\$argon2id\$v=19\$m=65536,t=3,p=4\$dummy"
        )
    }

    override fun toString(): String = "[PROTECTED]"
}
```

#### 3.2.2 UserRole

```kotlin
/**
 * 사용자 권한
 */
enum class UserRole {
    USER,       // 일반 사용자
    ADMIN;      // 관리자

    fun hasAdminPrivileges(): Boolean = this == ADMIN
}
```

#### 3.2.3 RefreshToken (Redis 모델)

```kotlin
/**
 * Refresh Token 데이터 (Redis 저장용)
 *
 * 도메인 엔티티가 아닌 인프라 모델이지만, 타입 안전성을 위해 도메인 레이어에 정의해요.
 */
data class RefreshToken(
    val id: RefreshTokenId,
    val userId: UserId,
    val tokenHash: String,          // 토큰 자체도 해싱하여 저장
    val deviceInfo: String?,        // 디바이스 정보 (optional)
    val expiresAt: Instant,
    val createdAt: Instant,
    val rotatedFrom: RefreshTokenId? = null,  // Rotation 추적
) {
    fun isExpired(): Boolean = Instant.now().isAfter(expiresAt)

    fun isValid(): Boolean = !isExpired()

    companion object {
        private val TTL = Duration.ofDays(14)

        fun create(
            userId: UserId,
            tokenHash: String,
            deviceInfo: String? = null,
        ): RefreshToken = RefreshToken(
            id = RefreshTokenId.generate(),
            userId = userId,
            tokenHash = tokenHash,
            deviceInfo = deviceInfo,
            expiresAt = Instant.now().plus(TTL),
            createdAt = Instant.now(),
        )

        /**
         * Token Rotation: 기존 토큰을 폐기하고 새 토큰 생성
         */
        fun rotateFrom(
            oldToken: RefreshToken,
            newTokenHash: String,
        ): RefreshToken = RefreshToken(
            id = RefreshTokenId.generate(),
            userId = oldToken.userId,
            tokenHash = newTokenHash,
            deviceInfo = oldToken.deviceInfo,
            expiresAt = Instant.now().plus(TTL),
            createdAt = Instant.now(),
            rotatedFrom = oldToken.id,
        )
    }
}

@JvmInline
value class RefreshTokenId(val value: Long) {
    companion object {
        fun generate(): RefreshTokenId = RefreshTokenId(TsidGenerator.generate())
    }
}
```

### 3.3 Domain Events

```kotlin
// 기존 UserEvent.kt에 추가

/**
 * 로그인 성공 이벤트
 */
data class UserLoggedInEvent(
    val userId: UserId,
    val loginAt: Instant,
) : UserEvent {
    override val eventId: String = TsidGenerator.generate().toString()
    override val occurredAt: Instant = Instant.now()
}

/**
 * 로그아웃 이벤트
 */
data class UserLoggedOutEvent(
    val userId: UserId,
    val logoutAt: Instant,
    val allDevices: Boolean = false,  // 모든 기기에서 로그아웃 여부
) : UserEvent {
    override val eventId: String = TsidGenerator.generate().toString()
    override val occurredAt: Instant = Instant.now()
}

/**
 * 계정 잠금 이벤트
 */
data class UserLockedEvent(
    val userId: UserId,
    val lockedUntil: Instant,
    val reason: String,
) : UserEvent {
    override val eventId: String = TsidGenerator.generate().toString()
    override val occurredAt: Instant = Instant.now()
}

/**
 * 비밀번호 변경 이벤트
 */
data class UserPasswordChangedEvent(
    val userId: UserId,
) : UserEvent {
    override val eventId: String = TsidGenerator.generate().toString()
    override val occurredAt: Instant = Instant.now()
}

/**
 * 토큰 갱신 이벤트
 */
data class TokenRotatedEvent(
    val userId: UserId,
    val oldTokenId: RefreshTokenId,
    val newTokenId: RefreshTokenId,
) : UserEvent {
    override val eventId: String = TsidGenerator.generate().toString()
    override val occurredAt: Instant = Instant.now()
}
```

### 3.4 Error Types

```kotlin
/**
 * 인증 관련 도메인 에러
 */
sealed interface AuthError : DomainError {

    /**
     * 잘못된 자격 증명 (이메일 또는 비밀번호 불일치)
     * 보안상 구체적인 이유를 노출하지 않아요.
     */
    data object InvalidCredentials : AuthError {
        override val code: String = "AUTH_INVALID_CREDENTIALS"
        override val message: String = "이메일 또는 비밀번호가 올바르지 않습니다"
    }

    /**
     * 만료된 Access Token
     */
    data object TokenExpired : AuthError {
        override val code: String = "AUTH_TOKEN_EXPIRED"
        override val message: String = "인증 토큰이 만료되었습니다"
    }

    /**
     * 유효하지 않은 토큰 (서명 불일치, 형식 오류 등)
     */
    data class TokenInvalid(val reason: String) : AuthError {
        override val code: String = "AUTH_TOKEN_INVALID"
        override val message: String = "유효하지 않은 토큰입니다: $reason"
    }

    /**
     * Refresh Token을 찾을 수 없음 (이미 폐기되었거나 존재하지 않음)
     */
    data object RefreshTokenNotFound : AuthError {
        override val code: String = "AUTH_REFRESH_TOKEN_NOT_FOUND"
        override val message: String = "Refresh Token을 찾을 수 없습니다"
    }

    /**
     * Refresh Token 만료
     */
    data object RefreshTokenExpired : AuthError {
        override val code: String = "AUTH_REFRESH_TOKEN_EXPIRED"
        override val message: String = "Refresh Token이 만료되었습니다. 다시 로그인해주세요"
    }

    /**
     * 계정 잠금 (로그인 실패 횟수 초과)
     */
    data class AccountLocked(
        val userId: UserId,
        val lockedUntil: Instant,
    ) : AuthError {
        override val code: String = "AUTH_ACCOUNT_LOCKED"
        override val message: String = "계정이 잠겼습니다. ${lockedUntil}까지 로그인할 수 없습니다"
    }

    /**
     * 계정 정지 (정책 위반)
     */
    data class AccountSuspended(val userId: UserId) : AuthError {
        override val code: String = "AUTH_ACCOUNT_SUSPENDED"
        override val message: String = "계정이 정지되었습니다. 고객센터에 문의해주세요"
    }

    /**
     * 계정 삭제됨
     */
    data class AccountDeleted(val userId: UserId) : AuthError {
        override val code: String = "AUTH_ACCOUNT_DELETED"
        override val message: String = "삭제된 계정입니다"
    }

    /**
     * 이메일 중복 (회원가입 시)
     */
    data class EmailAlreadyExists(val email: Email) : AuthError {
        override val code: String = "AUTH_EMAIL_ALREADY_EXISTS"
        override val message: String = "이미 등록된 이메일입니다"
    }
}
```

---

## 4. Use Cases 상세

### 4.1 Use Case C-01: 회원가입 (Register)

**목표**: 새로운 사용자 계정을 생성하고, 안전하게 저장해요.

**Input**: `RegisterCommand`
```kotlin
data class RegisterCommand(
    val email: String,
    val password: String,         // 평문 (서비스에서 해싱)
    val firstName: String,
    val lastName: String,
)
```

**Output**: `Result<UserDto, AuthError>`

**Sequence Diagram**:
```
┌──────┐     ┌─────────────────┐     ┌────────────────┐     ┌───────────────┐     ┌────────────┐
│Client│     │ AuthController  │     │CreateUserService│     │UserRepository │     │PasswordEncoder│
└──┬───┘     └───────┬─────────┘     └───────┬────────┘     └──────┬────────┘     └──────┬─────┘
   │                 │                        │                     │                    │
   │ POST /register  │                        │                     │                    │
   │────────────────>│                        │                     │                    │
   │                 │                        │                     │                    │
   │                 │  execute(command)      │                     │                    │
   │                 │───────────────────────>│                     │                    │
   │                 │                        │                     │                    │
   │                 │                        │  findByEmail()      │                    │
   │                 │                        │────────────────────>│                    │
   │                 │                        │                     │                    │
   │                 │                        │  null (없음)        │                    │
   │                 │                        │<────────────────────│                    │
   │                 │                        │                     │                    │
   │                 │                        │  encode(password)   │                    │
   │                 │                        │───────────────────────────────────────>│
   │                 │                        │                     │                    │
   │                 │                        │  HashedPassword     │                    │
   │                 │                        │<───────────────────────────────────────│
   │                 │                        │                     │                    │
   │                 │                        │  User.create()      │                    │
   │                 │                        │─────────┐           │                    │
   │                 │                        │         │           │                    │
   │                 │                        │<────────┘           │                    │
   │                 │                        │                     │                    │
   │                 │                        │  save(user)         │                    │
   │                 │                        │────────────────────>│                    │
   │                 │                        │                     │                    │
   │                 │                        │  User               │                    │
   │                 │                        │<────────────────────│                    │
   │                 │                        │                     │                    │
   │                 │  Result.success(UserDto)                     │                    │
   │                 │<───────────────────────│                     │                    │
   │                 │                        │                     │                    │
   │  201 Created    │                        │                     │                    │
   │<────────────────│                        │                     │                    │
   │                 │                        │                     │                    │
```

**비즈니스 규칙**:
1. 이메일 중복 검사 (DB Unique Constraint + Application 레벨)
2. 비밀번호 Argon2id 해싱
3. 초기 상태: `PENDING_VERIFICATION` (Phase 2에서 이메일 인증 추가)
4. `UserCreatedEvent` 발행

**Service 구현**:
```kotlin
@Service
@Transactional
class CreateUserService(
    private val userRepository: UserRepositoryPort,
    private val passwordEncoder: PasswordEncoderPort,
    eventPublisher: EventPublisher,
) : AbstractUserCommandService(userRepository, eventPublisher),
    CreateUserUseCase {

    override fun execute(command: RegisterCommand): Result<UserDto, AuthError> {
        // 1. 이메일 중복 검사
        val email = Email.of(command.email)
        if (userRepository.existsByEmail(email)) {
            return Result.failure(AuthError.EmailAlreadyExists(email))
        }

        // 2. 비밀번호 해싱
        val hashedPassword = passwordEncoder.encode(command.password)

        // 3. User 생성
        val user = User.create(
            email = email,
            name = UserName.of(command.firstName, command.lastName),
            passwordHash = hashedPassword,
        )

        // 4. 저장 및 이벤트 발행
        val savedUser = saveAndPublishEvents(user)

        return Result.success(UserDto.from(savedUser))
    }
}
```

---

### 4.2 Use Case C-02: 로그인 (Authenticate)

**목표**: 자격 증명을 검증하고, Access Token과 Refresh Token을 발급해요.

**Input**: `AuthenticateCommand`
```kotlin
data class AuthenticateCommand(
    val email: String,
    val password: String,
    val deviceInfo: String? = null,  // 디바이스 식별 (optional)
)
```

**Output**: `Result<TokenPairDto, AuthError>`
```kotlin
data class TokenPairDto(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresIn: Long,    // 초 단위
    val refreshTokenExpiresIn: Long,   // 초 단위
    val tokenType: String = "Bearer",
)
```

**Sequence Diagram**:
```
┌──────┐     ┌──────────────┐     ┌───────────────────┐     ┌───────────────┐     ┌─────────────┐     ┌───────────┐
│Client│     │AuthController│     │AuthenticateService│     │UserRepository │     │TokenProvider│     │TokenCache │
└──┬───┘     └──────┬───────┘     └─────────┬─────────┘     └──────┬────────┘     └──────┬──────┘     └─────┬─────┘
   │                │                        │                     │                     │                  │
   │ POST /login    │                        │                     │                     │                  │
   │───────────────>│                        │                     │                     │                  │
   │                │                        │                     │                     │                  │
   │                │  execute(command)      │                     │                     │                  │
   │                │───────────────────────>│                     │                     │                  │
   │                │                        │                     │                     │                  │
   │                │                        │  findByEmail()      │                     │                  │
   │                │                        │────────────────────>│                     │                  │
   │                │                        │                     │                     │                  │
   │                │                        │  User               │                     │                  │
   │                │                        │<────────────────────│                     │                  │
   │                │                        │                     │                     │                  │
   │                │                        │  user.canLogin()?   │                     │                  │
   │                │                        │─────────┐           │                     │                  │
   │                │                        │         │           │                     │                  │
   │                │                        │<────────┘           │                     │                  │
   │                │                        │                     │                     │                  │
   │                │                        │  matches(password)? │                     │                  │
   │                │                        │─────────┐           │                     │                  │
   │                │                        │         │           │                     │                  │
   │                │                        │<────────┘           │                     │                  │
   │                │                        │                     │                     │                  │
   │                │                        │  user.recordLoginSuccess()               │                  │
   │                │                        │─────────┐           │                     │                  │
   │                │                        │         │           │                     │                  │
   │                │                        │<────────┘           │                     │                  │
   │                │                        │                     │                     │                  │
   │                │                        │  generateAccessToken()                   │                  │
   │                │                        │─────────────────────────────────────────>│                  │
   │                │                        │                     │                     │                  │
   │                │                        │  accessToken        │                     │                  │
   │                │                        │<─────────────────────────────────────────│                  │
   │                │                        │                     │                     │                  │
   │                │                        │  generateRefreshToken()                  │                  │
   │                │                        │─────────────────────────────────────────>│                  │
   │                │                        │                     │                     │                  │
   │                │                        │  refreshToken       │                     │                  │
   │                │                        │<─────────────────────────────────────────│                  │
   │                │                        │                     │                     │                  │
   │                │                        │  save(refreshToken)                      │                  │
   │                │                        │────────────────────────────────────────────────────────────>│
   │                │                        │                     │                     │                  │
   │                │                        │  OK                 │                     │                  │
   │                │                        │<────────────────────────────────────────────────────────────│
   │                │                        │                     │                     │                  │
   │                │  Result.success(tokens)│                     │                     │                  │
   │                │<───────────────────────│                     │                     │                  │
   │                │                        │                     │                     │                  │
   │  200 OK        │                        │                     │                     │                  │
   │<───────────────│                        │                     │                     │                  │
```

**비즈니스 규칙**:
1. 이메일로 사용자 조회 (없으면 `InvalidCredentials`)
2. 계정 상태 확인 (LOCKED, SUSPENDED, DELETED 체크)
3. 비밀번호 검증 (실패 시 실패 횟수 증가, 5회 초과 시 30분 잠금)
4. 성공 시 `lastLoginAt` 업데이트, 실패 횟수 초기화
5. Access Token (30분) + Refresh Token (14일) 발급
6. Refresh Token은 Redis에 해시하여 저장

**Service 구현**:
```kotlin
@Service
@Transactional
class AuthenticateService(
    private val userRepository: UserRepositoryPort,
    private val passwordEncoder: PasswordEncoderPort,
    private val tokenProvider: TokenProviderPort,
    private val tokenCache: RefreshTokenCachePort,
    eventPublisher: EventPublisher,
) : AbstractUserCommandService(userRepository, eventPublisher),
    AuthenticateUseCase {

    override fun execute(command: AuthenticateCommand): Result<TokenPairDto, AuthError> {
        // 1. 사용자 조회
        val email = Email.of(command.email)
        val user = userRepository.findByEmail(email)
            ?: return handleInvalidCredentials(null)

        // 2. 계정 상태 확인
        if (!user.canLogin()) {
            return Result.failure(getCannotLoginError(user))
        }

        // 3. 비밀번호 검증
        if (!passwordEncoder.matches(command.password, user.passwordHash)) {
            return handleInvalidCredentials(user)
        }

        // 4. 로그인 성공 기록
        user.recordLoginSuccess()
        saveAndPublishEvents(user)

        // 5. 토큰 발급
        val accessToken = tokenProvider.generateAccessToken(user)
        val refreshTokenValue = tokenProvider.generateRefreshToken()

        // 6. Refresh Token Redis 저장 (해시하여 저장)
        val refreshToken = RefreshToken.create(
            userId = user.id,
            tokenHash = hashToken(refreshTokenValue),
            deviceInfo = command.deviceInfo,
        )
        tokenCache.save(refreshToken)

        return Result.success(
            TokenPairDto(
                accessToken = accessToken,
                refreshToken = refreshTokenValue,
                accessTokenExpiresIn = ACCESS_TOKEN_TTL.toSeconds(),
                refreshTokenExpiresIn = REFRESH_TOKEN_TTL.toSeconds(),
            )
        )
    }

    private fun handleInvalidCredentials(user: User?): Result<TokenPairDto, AuthError> {
        user?.let {
            it.recordLoginFailure()
            saveAndPublishEvents(it)
        }
        // 보안: 사용자 존재 여부와 관계없이 동일한 에러 반환
        return Result.failure(AuthError.InvalidCredentials)
    }

    companion object {
        private val ACCESS_TOKEN_TTL = Duration.ofMinutes(30)
        private val REFRESH_TOKEN_TTL = Duration.ofDays(14)
    }
}
```

---

### 4.3 Use Case C-03: 인증 필터링 (Authentication Filter)

**목표**: 모든 API 요청의 헤더를 검사하여 유효한 사용자인지 판단해요.

**Flow**:
```
Request → JwtAuthenticationFilter → SecurityContext → Controller
```

**Filter 구현**:
```kotlin
@Component
class JwtAuthenticationFilter(
    private val tokenProvider: TokenProviderPort,
    private val userRepository: UserReadRepositoryPort,
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        try {
            val token = extractToken(request)

            if (token != null && tokenProvider.validateToken(token)) {
                val userId = tokenProvider.getUserIdFromToken(token)
                val user = userRepository.findById(userId)

                if (user != null && user.canLogin()) {
                    val authentication = createAuthentication(user, token)
                    SecurityContextHolder.getContext().authentication = authentication
                }
            }
        } catch (e: Exception) {
            logger.debug("JWT authentication failed: ${e.message}")
            // 인증 실패 시 SecurityContext를 설정하지 않음
            // 보호된 엔드포인트는 403/401 반환
        }

        filterChain.doFilter(request, response)
    }

    private fun extractToken(request: HttpServletRequest): String? {
        val bearerToken = request.getHeader("Authorization")
        return if (bearerToken?.startsWith("Bearer ") == true) {
            bearerToken.substring(7)
        } else null
    }

    private fun createAuthentication(user: User, token: String): Authentication {
        val authorities = listOf(SimpleGrantedAuthority("ROLE_${user.role.name}"))
        val principal = CurrentUser(
            id = user.id,
            email = user.email,
            name = user.name,
            role = user.role,
        )
        return UsernamePasswordAuthenticationToken(principal, token, authorities)
    }

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        val path = request.requestURI
        return path.startsWith("/api/v1/auth/") ||
               path.startsWith("/api/v1/users/register") ||
               path.startsWith("/actuator/")
    }
}
```

**CurrentUser 컨텍스트**:
```kotlin
/**
 * 인증된 사용자 정보
 * Controller에서 @AuthenticationPrincipal로 주입받아 사용해요.
 */
data class CurrentUser(
    val id: UserId,
    val email: Email,
    val name: UserName,
    val role: UserRole,
) {
    fun isAdmin(): Boolean = role.hasAdminPrivileges()
}

// Controller에서 사용 예시
@GetMapping("/me")
fun getMe(@AuthenticationPrincipal currentUser: CurrentUser): UserDto {
    return userQueryService.getById(currentUser.id)
}
```

---

### 4.4 Use Case C-04: 토큰 갱신 (Refresh Token)

**목표**: Refresh Token을 검증하고, 새로운 Access Token과 Refresh Token을 발급해요 (Token Rotation).

**Input**: `RefreshTokenCommand`
```kotlin
data class RefreshTokenCommand(
    val refreshToken: String,
)
```

**Output**: `Result<TokenPairDto, AuthError>`

**Token Rotation 정책**:
- 갱신 시마다 새로운 Refresh Token 발급
- 기존 Refresh Token은 **즉시 폐기** (Grace Period 없음)
- 폐기된 토큰으로 요청 시 모든 토큰 무효화 (보안 강화)

**Sequence Diagram**:
```
┌──────┐     ┌──────────────┐     ┌──────────────────┐     ┌─────────────┐     ┌───────────┐
│Client│     │AuthController│     │RefreshTokenService│     │TokenProvider│     │TokenCache │
└──┬───┘     └──────┬───────┘     └────────┬─────────┘     └──────┬──────┘     └─────┬─────┘
   │                │                       │                     │                  │
   │ POST /refresh  │                       │                     │                  │
   │───────────────>│                       │                     │                  │
   │                │                       │                     │                  │
   │                │  execute(command)     │                     │                  │
   │                │──────────────────────>│                     │                  │
   │                │                       │                     │                  │
   │                │                       │  findByTokenHash()  │                  │
   │                │                       │─────────────────────────────────────>│
   │                │                       │                     │                  │
   │                │                       │  RefreshToken       │                  │
   │                │                       │<─────────────────────────────────────│
   │                │                       │                     │                  │
   │                │                       │  validate(token)    │                  │
   │                │                       │────────┐            │                  │
   │                │                       │        │            │                  │
   │                │                       │<───────┘            │                  │
   │                │                       │                     │                  │
   │                │                       │  delete(oldToken)   │                  │
   │                │                       │─────────────────────────────────────>│
   │                │                       │                     │                  │
   │                │                       │  generateTokens()   │                  │
   │                │                       │────────────────────>│                  │
   │                │                       │                     │                  │
   │                │                       │  newTokens          │                  │
   │                │                       │<────────────────────│                  │
   │                │                       │                     │                  │
   │                │                       │  save(newRefreshToken)               │
   │                │                       │─────────────────────────────────────>│
   │                │                       │                     │                  │
   │                │  Result.success(tokens)                     │                  │
   │                │<──────────────────────│                     │                  │
   │                │                       │                     │                  │
   │  200 OK        │                       │                     │                  │
   │<───────────────│                       │                     │                  │
```

**Service 구현**:
```kotlin
@Service
@Transactional
class RefreshTokenService(
    private val userRepository: UserReadRepositoryPort,
    private val tokenProvider: TokenProviderPort,
    private val tokenCache: RefreshTokenCachePort,
    private val eventPublisher: EventPublisher,
) : RefreshTokenUseCase {

    override fun execute(command: RefreshTokenCommand): Result<TokenPairDto, AuthError> {
        // 1. 토큰 해시로 Redis에서 조회
        val tokenHash = hashToken(command.refreshToken)
        val storedToken = tokenCache.findByTokenHash(tokenHash)
            ?: return handleTokenReuse(command.refreshToken)

        // 2. 만료 확인
        if (storedToken.isExpired()) {
            tokenCache.delete(storedToken.id)
            return Result.failure(AuthError.RefreshTokenExpired)
        }

        // 3. 사용자 조회 및 상태 확인
        val user = userRepository.findById(storedToken.userId)
            ?: return Result.failure(AuthError.InvalidCredentials)

        if (!user.canLogin()) {
            tokenCache.deleteAllByUserId(storedToken.userId)
            return Result.failure(getCannotLoginError(user))
        }

        // 4. 기존 토큰 즉시 폐기
        tokenCache.delete(storedToken.id)

        // 5. 새 토큰 발급 (Rotation)
        val newAccessToken = tokenProvider.generateAccessToken(user)
        val newRefreshTokenValue = tokenProvider.generateRefreshToken()

        val newRefreshToken = RefreshToken.rotateFrom(
            oldToken = storedToken,
            newTokenHash = hashToken(newRefreshTokenValue),
        )
        tokenCache.save(newRefreshToken)

        // 6. 이벤트 발행
        eventPublisher.publish(
            TokenRotatedEvent(
                userId = user.id,
                oldTokenId = storedToken.id,
                newTokenId = newRefreshToken.id,
            )
        )

        return Result.success(
            TokenPairDto(
                accessToken = newAccessToken,
                refreshToken = newRefreshTokenValue,
                accessTokenExpiresIn = ACCESS_TOKEN_TTL.toSeconds(),
                refreshTokenExpiresIn = REFRESH_TOKEN_TTL.toSeconds(),
            )
        )
    }

    /**
     * 토큰 재사용 감지 시 보안 조치
     *
     * 이미 사용된(폐기된) 토큰으로 요청이 들어오면,
     * 해당 사용자의 모든 토큰을 무효화해요. (토큰 탈취 의심)
     */
    private fun handleTokenReuse(token: String): Result<TokenPairDto, AuthError> {
        // rotatedFrom으로 추적하여 원래 사용자 찾기 시도
        // 여기서는 단순히 에러 반환 (Phase 2에서 보안 강화)
        logger.warn("Potential token reuse detected")
        return Result.failure(AuthError.RefreshTokenNotFound)
    }
}
```

---

### 4.5 Use Case C-05: 로그아웃 (Logout)

**목표**: 현재 세션의 Refresh Token을 폐기하거나, 모든 기기에서 로그아웃해요.

**Input**: `LogoutCommand`
```kotlin
data class LogoutCommand(
    val refreshToken: String?,        // 특정 토큰만 폐기
    val allDevices: Boolean = false,  // true면 모든 기기에서 로그아웃
)
```

**Output**: `Result<Unit, AuthError>`

**Service 구현**:
```kotlin
@Service
@Transactional
class LogoutService(
    private val tokenCache: RefreshTokenCachePort,
    private val eventPublisher: EventPublisher,
) : LogoutUseCase {

    override fun execute(
        command: LogoutCommand,
        currentUser: CurrentUser,
    ): Result<Unit, AuthError> {

        if (command.allDevices) {
            // 모든 기기에서 로그아웃
            tokenCache.deleteAllByUserId(currentUser.id)

            eventPublisher.publish(
                UserLoggedOutEvent(
                    userId = currentUser.id,
                    logoutAt = Instant.now(),
                    allDevices = true,
                )
            )
        } else if (command.refreshToken != null) {
            // 특정 토큰만 폐기
            val tokenHash = hashToken(command.refreshToken)
            tokenCache.deleteByTokenHash(tokenHash)

            eventPublisher.publish(
                UserLoggedOutEvent(
                    userId = currentUser.id,
                    logoutAt = Instant.now(),
                    allDevices = false,
                )
            )
        }

        return Result.success(Unit)
    }
}
```

---

## 5. API 명세

### 5.1 엔드포인트 목록

| Method | Path | 설명 | 인증 |
|--------|------|------|------|
| `POST` | `/api/v1/users/register` | 회원가입 | ❌ |
| `POST` | `/api/v1/auth/login` | 로그인 | ❌ |
| `POST` | `/api/v1/auth/refresh` | 토큰 갱신 | ❌ |
| `POST` | `/api/v1/auth/logout` | 로그아웃 | ✅ |
| `GET` | `/api/v1/users/me` | 내 정보 조회 | ✅ |
| `PATCH` | `/api/v1/users/me` | 내 정보 수정 | ✅ |
| `DELETE` | `/api/v1/users/me` | 회원 탈퇴 | ✅ |

### 5.2 요청/응답 스키마

#### 5.2.1 회원가입

**Request**:
```http
POST /api/v1/users/register
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "SecureP@ss123!",
  "firstName": "길동",
  "lastName": "홍"
}
```

**Response (201 Created)**:
```json
{
  "id": "438792157348929536",
  "email": "user@example.com",
  "firstName": "길동",
  "lastName": "홍",
  "status": "PENDING_VERIFICATION",
  "createdAt": "2026-01-20T10:30:00Z"
}
```

**비밀번호 규칙**:
- 최소 8자 이상
- 영문 대문자, 소문자, 숫자, 특수문자 중 3가지 이상 포함
- 연속된 문자/숫자 3자 이상 금지 (예: `abc`, `123`)

#### 5.2.2 로그인

**Request**:
```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "SecureP@ss123!",
  "deviceInfo": "iPhone 15 Pro / iOS 18.0"
}
```

**Response (200 OK)**:
```json
{
  "accessToken": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "dGhpcyBpcyBhIHJlZnJlc2ggdG9rZW4...",
  "accessTokenExpiresIn": 1800,
  "refreshTokenExpiresIn": 1209600,
  "tokenType": "Bearer"
}
```

#### 5.2.3 토큰 갱신

**Request**:
```http
POST /api/v1/auth/refresh
Content-Type: application/json

{
  "refreshToken": "dGhpcyBpcyBhIHJlZnJlc2ggdG9rZW4..."
}
```

**Response (200 OK)**:
```json
{
  "accessToken": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "bmV3IHJlZnJlc2ggdG9rZW4...",
  "accessTokenExpiresIn": 1800,
  "refreshTokenExpiresIn": 1209600,
  "tokenType": "Bearer"
}
```

#### 5.2.4 로그아웃

**Request**:
```http
POST /api/v1/auth/logout
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "refreshToken": "dGhpcyBpcyBhIHJlZnJlc2ggdG9rZW4...",
  "allDevices": false
}
```

**Response (204 No Content)**:
```
(empty body)
```

### 5.3 에러 응답 형식 (RFC 7807)

모든 에러는 RFC 7807 Problem Details 형식을 따라요.

```json
{
  "type": "https://api.virtualbank.com/errors/auth-invalid-credentials",
  "title": "Invalid Credentials",
  "status": 401,
  "detail": "이메일 또는 비밀번호가 올바르지 않습니다",
  "instance": "/api/v1/auth/login",
  "errorCode": "AUTH_INVALID_CREDENTIALS",
  "timestamp": "2026-01-20T10:30:00Z",
  "traceId": "abc123def456"
}
```

---

## 6. 보안 설계

### 6.1 비밀번호 해싱 (Argon2id)

**선택 이유**:
- OWASP 권장 알고리즘
- Memory-hard: GPU/ASIC 공격에 강함
- Side-channel 공격 방어

**설정값**:
```kotlin
object Argon2Config {
    const val MEMORY_COST = 65536   // 64MB
    const val TIME_COST = 3         // iterations
    const val PARALLELISM = 4       // threads
    const val HASH_LENGTH = 32      // bytes
    const val SALT_LENGTH = 16      // bytes
}
```

**Port 정의**:
```kotlin
interface PasswordEncoderPort {
    /**
     * 평문 비밀번호를 해싱해요.
     */
    fun encode(rawPassword: String): HashedPassword

    /**
     * 평문 비밀번호와 해시된 비밀번호를 비교해요.
     */
    fun matches(rawPassword: String, encodedPassword: HashedPassword): Boolean
}
```

**Adapter 구현**:
```kotlin
@Component
class Argon2PasswordEncoderAdapter : PasswordEncoderPort {

    private val encoder = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()

    override fun encode(rawPassword: String): HashedPassword {
        return HashedPassword(encoder.encode(rawPassword))
    }

    override fun matches(rawPassword: String, encodedPassword: HashedPassword): Boolean {
        return encoder.matches(rawPassword, encodedPassword.value)
    }
}
```

### 6.2 PII 암호화 (AES-256-GCM)

**적용 대상**:
- 전화번호
- 주민등록번호 (Phase 2+)

**설정**:
```yaml
# application.yml
security:
  encryption:
    algorithm: AES/GCM/NoPadding
    key-size: 256
    # 키는 환경변수로 주입
    # ENCRYPTION_KEY: base64 encoded 32-byte key
```

**Port 정의**:
```kotlin
interface EncryptionPort {
    fun encrypt(plainText: String): EncryptedValue
    fun decrypt(encryptedValue: EncryptedValue): String
}

@JvmInline
value class EncryptedValue(val value: String) {
    // Base64(IV + Ciphertext + AuthTag) 형식
}
```

### 6.3 마스킹 정책

API 응답 시 PII 마스킹:

| 데이터 | 원본 | 마스킹 결과 |
|--------|------|-------------|
| 이메일 | `test@example.com` | `te***@example.com` |
| 전화번호 | `010-1234-5678` | `010-****-5678` |
| 이름 | `홍길동` | `홍**` |

```kotlin
object MaskingUtils {
    fun maskEmail(email: String): String {
        val parts = email.split("@")
        val localPart = parts[0]
        val domain = parts[1]
        val masked = if (localPart.length <= 2) {
            "*".repeat(localPart.length)
        } else {
            localPart.take(2) + "*".repeat(localPart.length - 2)
        }
        return "$masked@$domain"
    }

    fun maskPhone(phone: String): String {
        // 010-1234-5678 → 010-****-5678
        return phone.replace(Regex("(\\d{3})-\\d{4}-(\\d{4})"), "$1-****-$2")
    }

    fun maskName(name: String): String {
        return if (name.length <= 1) "*"
        else name.first() + "*".repeat(name.length - 1)
    }
}
```

### 6.4 JWT 설계 (RS256)

**선택 이유**:
- 비대칭 키: Private Key(서명) / Public Key(검증) 분리
- 마이크로서비스 환경에서 Public Key만 공유하여 검증 가능
- Key Rotation 용이

**Access Token 구조**:
```json
{
  "header": {
    "alg": "RS256",
    "typ": "JWT",
    "kid": "key-2026-01"
  },
  "payload": {
    "sub": "438792157348929536",
    "email": "user@example.com",
    "role": "USER",
    "iat": 1705746600,
    "exp": 1705748400,
    "iss": "virtualbank.com",
    "aud": "virtualbank-api"
  },
  "signature": "..."
}
```

**설정**:
```yaml
# application.yml
jwt:
  access-token:
    ttl: 30m
  refresh-token:
    ttl: 14d
  issuer: virtualbank.com
  audience: virtualbank-api
  # RSA 키는 파일 또는 환경변수로 주입
  # JWT_PRIVATE_KEY_PATH: /secrets/jwt-private.pem
  # JWT_PUBLIC_KEY_PATH: /secrets/jwt-public.pem
```

**Port 정의**:
```kotlin
interface TokenProviderPort {
    /**
     * Access Token 생성
     */
    fun generateAccessToken(user: User): String

    /**
     * Refresh Token 값 생성 (무작위 문자열)
     */
    fun generateRefreshToken(): String

    /**
     * Access Token 검증
     */
    fun validateToken(token: String): Boolean

    /**
     * Access Token에서 UserId 추출
     */
    fun getUserIdFromToken(token: String): UserId

    /**
     * Access Token에서 Role 추출
     */
    fun getRoleFromToken(token: String): UserRole
}
```

### 6.5 Refresh Token Rotation

```
[최초 로그인]
Client ← Server: AT1, RT1
           ↓
        Redis: RT1 저장

[토큰 갱신]
Client → Server: RT1
           ↓
        Redis: RT1 삭제, RT2 저장
           ↓
Client ← Server: AT2, RT2

[토큰 재사용 시도 (탈취 의심)]
Client → Server: RT1 (이미 폐기됨)
           ↓
        Redis: RT1 없음 → 에러 반환
        (Phase 2: 해당 사용자 모든 토큰 무효화)
```

---

## 7. 인프라스트럭처 설계

### 7.1 DB 스키마 변경

기존 `users` 테이블에 인증 관련 컬럼 추가:

```sql
-- V2__add_auth_columns.sql (Flyway Migration)

ALTER TABLE users
ADD COLUMN password_hash VARCHAR(255) NOT NULL DEFAULT '',
ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER',
ADD COLUMN failed_login_attempts INT NOT NULL DEFAULT 0,
ADD COLUMN locked_until TIMESTAMP WITH TIME ZONE NULL;

-- 인덱스
CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_locked_until ON users(locked_until) WHERE locked_until IS NOT NULL;

-- password_hash NOT NULL 제약조건은 기존 데이터 마이그레이션 후 적용
-- ALTER TABLE users ALTER COLUMN password_hash DROP DEFAULT;

COMMENT ON COLUMN users.password_hash IS 'Argon2id 해시된 비밀번호';
COMMENT ON COLUMN users.role IS '사용자 권한 (USER, ADMIN)';
COMMENT ON COLUMN users.failed_login_attempts IS '연속 로그인 실패 횟수';
COMMENT ON COLUMN users.locked_until IS '계정 잠금 해제 시간';
```

**최종 스키마**:
```sql
CREATE TABLE users (
    id                     BIGINT PRIMARY KEY,
    email                  VARCHAR(255) NOT NULL UNIQUE,
    first_name             VARCHAR(50) NOT NULL,
    last_name              VARCHAR(50) NOT NULL,
    password_hash          VARCHAR(255) NOT NULL,
    role                   VARCHAR(20) NOT NULL DEFAULT 'USER',
    status                 VARCHAR(30) NOT NULL DEFAULT 'PENDING_VERIFICATION',
    failed_login_attempts  INT NOT NULL DEFAULT 0,
    locked_until           TIMESTAMP WITH TIME ZONE,
    last_login_at          TIMESTAMP WITH TIME ZONE,
    created_at             TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at             TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by             BIGINT NOT NULL,
    updated_by             BIGINT NOT NULL,
    deleted_at             TIMESTAMP WITH TIME ZONE,
    deleted_by             BIGINT,
    version                BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_status ON users(status);
CREATE INDEX idx_users_role ON users(role);
```

### 7.2 Redis 키 설계

**Refresh Token 저장**:
```
Key Pattern: refresh_token:{tokenId}
Value: JSON
TTL: 14 days

{
  "id": "438792157348929536",
  "userId": "438792157348929537",
  "tokenHash": "sha256:abc123...",
  "deviceInfo": "iPhone 15 Pro / iOS 18.0",
  "expiresAt": "2026-02-03T10:30:00Z",
  "createdAt": "2026-01-20T10:30:00Z",
  "rotatedFrom": null
}
```

**사용자별 토큰 목록** (빠른 "모든 기기 로그아웃" 지원):
```
Key Pattern: user_tokens:{userId}
Value: SET of tokenIds
TTL: 14 days

SADD user_tokens:438792157348929537 438792157348929536
```

**Port 정의**:
```kotlin
interface RefreshTokenCachePort {
    fun save(token: RefreshToken)
    fun findById(id: RefreshTokenId): RefreshToken?
    fun findByTokenHash(tokenHash: String): RefreshToken?
    fun delete(id: RefreshTokenId)
    fun deleteByTokenHash(tokenHash: String)
    fun deleteAllByUserId(userId: UserId)
    fun findAllByUserId(userId: UserId): List<RefreshToken>
}
```

### 7.3 의존성 라이브러리

`gradle/libs.versions.toml` 추가:
```toml
[versions]
jjwt = "0.12.5"
bouncycastle = "1.77"

[libraries]
# JWT
jjwt-api = { module = "io.jsonwebtoken:jjwt-api", version.ref = "jjwt" }
jjwt-impl = { module = "io.jsonwebtoken:jjwt-impl", version.ref = "jjwt" }
jjwt-jackson = { module = "io.jsonwebtoken:jjwt-jackson", version.ref = "jjwt" }

# Bouncy Castle (RSA 키 로딩)
bouncycastle = { module = "org.bouncycastle:bcprov-jdk18on", version.ref = "bouncycastle" }
```

`modules/domains/user/build.gradle.kts`:
```kotlin
dependencies {
    // 기존 의존성...

    // Spring Security (Argon2, 기타 보안 유틸)
    implementation(libs.spring.boot.starter.security)

    // Redis
    implementation(libs.spring.boot.starter.data.redis)
}
```

`apps/service/build.gradle.kts`:
```kotlin
dependencies {
    // 기존 의존성...

    // JWT
    implementation(libs.jjwt.api)
    runtimeOnly(libs.jjwt.impl)
    runtimeOnly(libs.jjwt.jackson)
    runtimeOnly(libs.bouncycastle)
}
```

---

## 8. 에러 코드 체계

### 8.1 에러 코드 목록

| 코드 | HTTP Status | 설명 |
|------|-------------|------|
| `AUTH_INVALID_CREDENTIALS` | 401 | 이메일 또는 비밀번호 불일치 |
| `AUTH_TOKEN_EXPIRED` | 401 | Access Token 만료 |
| `AUTH_TOKEN_INVALID` | 401 | 유효하지 않은 토큰 |
| `AUTH_REFRESH_TOKEN_NOT_FOUND` | 401 | Refresh Token 없음 |
| `AUTH_REFRESH_TOKEN_EXPIRED` | 401 | Refresh Token 만료 |
| `AUTH_ACCOUNT_LOCKED` | 403 | 계정 잠금 (로그인 실패 초과) |
| `AUTH_ACCOUNT_SUSPENDED` | 403 | 계정 정지 |
| `AUTH_ACCOUNT_DELETED` | 403 | 삭제된 계정 |
| `AUTH_EMAIL_ALREADY_EXISTS` | 409 | 이메일 중복 |
| `AUTH_WEAK_PASSWORD` | 400 | 비밀번호 규칙 미충족 |

### 8.2 HTTP Status 매핑

```kotlin
fun AuthError.toHttpStatus(): HttpStatus = when (this) {
    is AuthError.InvalidCredentials -> HttpStatus.UNAUTHORIZED
    is AuthError.TokenExpired -> HttpStatus.UNAUTHORIZED
    is AuthError.TokenInvalid -> HttpStatus.UNAUTHORIZED
    is AuthError.RefreshTokenNotFound -> HttpStatus.UNAUTHORIZED
    is AuthError.RefreshTokenExpired -> HttpStatus.UNAUTHORIZED
    is AuthError.AccountLocked -> HttpStatus.FORBIDDEN
    is AuthError.AccountSuspended -> HttpStatus.FORBIDDEN
    is AuthError.AccountDeleted -> HttpStatus.FORBIDDEN
    is AuthError.EmailAlreadyExists -> HttpStatus.CONFLICT
}
```

---

## 9. 구현 로드맵

### 9.1 주차별 계획

| 주차 | 작업 항목 | 산출물 |
|------|----------|--------|
| **Week 1** | JWT 검증 인프라 | `JwtTokenProviderAdapter`, `JwtAuthenticationFilter`, `SecurityConfig` |
| **Week 2** | 로그인 구현 | `AuthenticateService`, `AuthController`, `PasswordEncoderPort/Adapter` |
| **Week 3** | 회원가입 확장 | `CreateUserService` 수정, Password 해싱, DB 마이그레이션 |
| **Week 4** | Refresh Token | `RefreshTokenService`, `RedisRefreshTokenCacheAdapter`, Token Rotation |
| **Week 5** | 마무리 | 로그아웃, E2E 테스트, API 문서화, AGENTS.md |

### 9.2 구현 순서 (TDD)

```
Week 1: JWT 검증
├── [Test] TokenProviderPortTest
│   ├── generateAccessToken_성공
│   ├── validateToken_유효한토큰_성공
│   ├── validateToken_만료된토큰_실패
│   └── getUserIdFromToken_성공
├── [Impl] JwtTokenProviderAdapter
├── [Test] JwtAuthenticationFilterTest
└── [Impl] JwtAuthenticationFilter, SecurityConfig

Week 2: 로그인
├── [Test] PasswordEncoderPortTest
│   ├── encode_성공
│   └── matches_일치_성공
├── [Impl] Argon2PasswordEncoderAdapter
├── [Test] AuthenticateServiceTest
│   ├── execute_성공
│   ├── execute_잘못된비밀번호_실패
│   ├── execute_존재하지않는이메일_실패
│   ├── execute_잠긴계정_실패
│   └── execute_5회실패_계정잠금
├── [Impl] AuthenticateService
└── [Impl] AuthController

Week 3: 회원가입
├── [Migration] V2__add_auth_columns.sql
├── [Test] CreateUserServiceTest (확장)
│   ├── execute_비밀번호해싱_성공
│   └── execute_이메일중복_실패
├── [Impl] CreateUserService 수정
└── [Impl] UserJpaEntity, UserMapper 수정

Week 4: Refresh Token
├── [Test] RefreshTokenCachePortTest
│   ├── save_성공
│   ├── findByTokenHash_성공
│   └── deleteAllByUserId_성공
├── [Impl] RedisRefreshTokenCacheAdapter
├── [Test] RefreshTokenServiceTest
│   ├── execute_성공_토큰로테이션
│   ├── execute_만료된토큰_실패
│   └── execute_존재하지않는토큰_실패
└── [Impl] RefreshTokenService

Week 5: 마무리
├── [Test] LogoutServiceTest
├── [Impl] LogoutService
├── [E2E] AuthIntegrationTest
│   ├── 회원가입_로그인_토큰갱신_로그아웃_전체흐름
│   └── 로그인실패_5회_계정잠금
├── [Docs] API 문서 (OpenAPI)
└── [Docs] AGENTS.md 작성
```

---

## 10. Definition of Done

### 10.1 기능 체크리스트

- [ ] **회원가입**: 이메일/비밀번호로 가입, 비밀번호 Argon2id 해싱
- [ ] **로그인**: 자격 증명 검증, Access Token + Refresh Token 발급
- [ ] **토큰 검증**: JWT 서명/만료 검증, SecurityContext 주입
- [ ] **토큰 갱신**: Refresh Token Rotation, 기존 토큰 즉시 폐기
- [ ] **로그아웃**: 단일 기기 / 모든 기기 로그아웃

### 10.2 보안 체크리스트

- [ ] **비밀번호 해싱**: DB에 평문 비밀번호 저장 안 함 (Argon2id)
- [ ] **토큰 보안**: RS256 서명, 적절한 TTL 설정
- [ ] **계정 잠금**: 5회 로그인 실패 시 30분 잠금
- [ ] **에러 메시지**: 사용자 존재 여부 노출하지 않음

### 10.3 통합 체크리스트

- [ ] **Member A/B 연동**: 인증된 토큰으로 타 서비스 API 호출 시 `CurrentUser` 주입
- [ ] **401/403 응답**: 미인증/권한 없음 시 명확한 에러 반환
- [ ] **RFC 7807**: 모든 에러 응답이 Problem Details 형식

### 10.4 품질 체크리스트

- [ ] **테스트 커버리지**: 도메인 로직 90% 이상
- [ ] **API 문서**: OpenAPI Spec 작성
- [ ] **AGENTS.md**: 모듈 가이드 문서 작성
- [ ] **코드 리뷰**: PR 승인 완료

---

## 부록

### A. 참고 자료

- [OWASP Authentication Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Authentication_Cheat_Sheet.html)
- [OWASP Password Storage Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)
- [JWT Best Practices](https://datatracker.ietf.org/doc/html/rfc8725)
- [RFC 7807 - Problem Details](https://datatracker.ietf.org/doc/html/rfc7807)

### B. 용어 정의

| 용어 | 설명 |
|------|------|
| **Access Token** | API 인증에 사용되는 짧은 수명의 JWT |
| **Refresh Token** | Access Token 갱신에 사용되는 긴 수명의 토큰 |
| **Token Rotation** | Refresh Token 사용 시 새 토큰 발급, 기존 토큰 폐기 |
| **PII** | Personally Identifiable Information (개인식별정보) |
| **KYC** | Know Your Customer (고객 신원 확인) |

### C. 변경 이력

| 버전 | 날짜 | 변경 내용 | 작성자 |
|------|------|----------|--------|
| 1.0.0 | 2026-01-20 | 최초 작성 | Member C |