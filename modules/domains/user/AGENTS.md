# User Domain - AGENTS.md

User 도메인은 이 템플릿의 **참조 구현(Reference Implementation)**이에요. 새로운 도메인을 만들 때 이 모듈의 구조와 패턴을 그대로 따라주세요.

## 이 모듈이 하는 일

```yaml
Module:
  Name: User Domain
  Type: Domain Module (Bounded Context)
  Package: com.template.user
  Role: 사용자 관리 비즈니스 로직

Architecture:
  Pattern: Hexagonal (Ports & Adapters)
  Aggregate: User
  Events: CloudEvents 1.0
  Error Handling: Result<T, UserError>

Key Responsibilities:
  - 사용자 생성, 조회, 수정, 삭제 (CRUD)
  - 상태 전이 관리 (PENDING → ACTIVE → INACTIVE/SUSPENDED/LOCKED/DELETED)
  - 이메일 중복 검증
  - 도메인 이벤트 발행
  - 인증 (로그인/로그아웃/토큰 갱신) - Member C (Gatekeeper)
  - 비밀번호 해싱 (Argon2id)
  - JWT RS256 토큰 발급/검증
  - Refresh Token Rotation (Redis)
  - 계정 잠금 (Brute Force 방어)
```

## 디렉토리 구조

```
modules/domains/user/
├── src/main/kotlin/com/template/user/
│   ├── domain/                    # 순수 Kotlin (Spring 비의존!)
│   │   ├── model/
│   │   │   └── User.kt            # AggregateRoot - 핵심 비즈니스 로직
│   │   ├── vo/                    # Value Objects
│   │   │   ├── UserId.kt          # TSID 기반 ID (@JvmInline)
│   │   │   ├── Email.kt           # 이메일 검증
│   │   │   ├── UserName.kt        # 이름 (firstName + lastName)
│   │   │   ├── UserStatus.kt      # 상태 머신 (enum) - LOCKED 포함
│   │   │   ├── HashedPassword.kt  # 해시 비밀번호 VO (toString=[PROTECTED])
│   │   │   └── UserRole.kt        # USER/ADMIN 역할 enum
│   │   ├── event/
│   │   │   ├── UserEvent.kt       # 도메인 이벤트들 (sealed class)
│   │   │   │   ├── UserCreated/Updated/EmailChanged/StatusChanged/Deleted
│   │   │   │   ├── UserLoggedInEvent      # 로그인 성공
│   │   │   │   ├── UserLoggedOutEvent     # 로그아웃
│   │   │   │   ├── UserLockedEvent        # 계정 잠금
│   │   │   │   └── UserPasswordChangedEvent  # 비밀번호 변경
│   │   │   └── UserEventUpcasters.kt  # 이벤트 버전 마이그레이션
│   │   ├── error/
│   │   │   ├── UserError.kt       # 사용자 도메인 에러 (sealed interface)
│   │   │   └── AuthError.kt       # 인증 에러 (sealed interface)
│   │   │       ├── InvalidCredentials  # User Enumeration 방지
│   │   │       ├── AccountLocked / LoginNotAllowed
│   │   │       ├── TokenExpired / InvalidToken
│   │   │       ├── RefreshTokenNotFound / RefreshTokenExpired
│   │   │       └── WeakPassword / AccessDenied
│   │   └── model/
│   │       ├── User.kt            # AggregateRoot + 인증 비즈니스 로직
│   │       └── RefreshToken.kt    # Refresh Token 도메인 모델 (data class)
│   │
│   ├── application/               # 유스케이스 레이어
│   │   ├── port/
│   │   │   ├── input/             # UseCase 인터페이스들
│   │   │   │   ├── CreateUserUseCase.kt
│   │   │   │   ├── AuthenticateUseCase.kt   # 로그인
│   │   │   │   ├── RefreshTokenUseCase.kt   # 토큰 갱신
│   │   │   │   ├── LogoutUseCase.kt         # 로그아웃
│   │   │   │   └── ...
│   │   │   └── output/            # 아웃풋 포트들
│   │   │       ├── UserRepositoryPort.kt
│   │   │       ├── PasswordEncoderPort.kt     # 비밀번호 해싱 추상화
│   │   │       ├── TokenProviderPort.kt       # JWT 생성/검증 추상화
│   │   │       └── RefreshTokenCachePort.kt   # Redis Refresh Token 캐시
│   │   ├── service/               # UseCase 구현체들
│   │   │   ├── AbstractUserCommandService.kt
│   │   │   ├── CreateUserService.kt           # + PasswordEncoderPort 의존
│   │   │   ├── AuthenticateService.kt         # 로그인 (TODO)
│   │   │   ├── RefreshTokenService.kt         # 토큰 갱신 (TODO)
│   │   │   ├── LogoutService.kt               # 로그아웃 (TODO)
│   │   │   └── ...
│   │   ├── query/
│   │   │   └── UserReadModel.kt   # CQRS 읽기 모델
│   │   └── dto/
│   │       ├── UserDto.kt         # API 응답 DTO
│   │       └── AuthDto.kt         # 인증 DTO (LoginRequest, TokenResponse 등)
│   │
│   └── adapter/output/
│       ├── persistence/           # JPA 어댑터
│       │   ├── UserJpaEntity.kt   # + passwordHash, role, failedLoginAttempts, lockedUntil
│       │   ├── UserJpaRepository.kt
│       │   ├── UserMapper.kt      # + 인증 필드 매핑
│       │   └── UserRepositoryAdapter.kt
│       ├── security/              # 보안 어댑터
│       │   └── Argon2PasswordEncoderAdapter.kt  # Argon2id 해싱 (TODO)
│       └── cache/                 # 캐시 어댑터
│           └── RedisRefreshTokenCacheAdapter.kt  # Redis 캐시 (TODO)
│
└── src/test/kotlin/com/template/user/
    ├── domain/
    │   ├── model/
    │   │   ├── UserTest.kt            # 기존 도메인 테스트
    │   │   ├── UserAuthTest.kt        # 인증 비즈니스 로직 테스트 (TODO)
    │   │   └── RefreshTokenTest.kt    # RefreshToken 모델 테스트 (TODO)
    │   ├── vo/
    │   │   ├── HashedPasswordTest.kt  # 해시 비밀번호 VO 테스트
    │   │   └── UserRoleTest.kt        # 역할 enum 테스트 (TODO)
    │   ├── error/
    │   │   └── AuthErrorTest.kt       # 인증 에러 테스트 (TODO)
    │   └── event/
    │       └── AuthEventTest.kt       # 인증 이벤트 테스트 (TODO)
    ├── application/service/
    │   ├── AuthenticateServiceTest.kt     # 로그인 서비스 테스트 (TODO)
    │   ├── RefreshTokenServiceTest.kt     # 토큰 갱신 서비스 테스트 (TODO)
    │   └── LogoutServiceTest.kt           # 로그아웃 서비스 테스트 (TODO)
    └── adapter/output/security/
        └── Argon2PasswordEncoderAdapterTest.kt  # 해싱 어댑터 테스트 (TODO)
```

## 주요 파일들과 특징

### User.kt (AggregateRoot)

User 도메인의 핵심이에요. **모든 비즈니스 로직**이 여기에 있어요.

```kotlin
class User private constructor(  // private 생성자!
    override val id: UserId,
    _email: Email,
    _name: UserName,
    _status: UserStatus,
    _lastLoginAt: Instant?,
    _passwordHash: HashedPassword,    // 인증용 필드
    _role: UserRole,                  // 역할
    _failedLoginAttempts: Int,        // 실패 횟수
    _lockedUntil: Instant?,           // 잠금 해제 시간
    val createdAt: Instant,
) : AbstractAggregateRoot<UserId>() {

    companion object {
        const val MAX_FAILED_LOGIN_ATTEMPTS = 5
        const val LOCK_DURATION_MINUTES = 30L

        // 새 사용자 생성 (이벤트 O)
        fun create(email, name, passwordHash, role = USER): User
        // DB에서 복원 (이벤트 X) - 인증 필드 기본값 있음
        fun reconstitute(..., passwordHash, role = USER,
            failedLoginAttempts = 0, lockedUntil = null, ...): User
    }

    // 인증 비즈니스 로직
    fun canLogin(): Result<Unit, AuthError>          // 상태+잠금 확인, 자동 해제 포함
    fun recordLoginSuccess(deviceInfo?)               // 실패 횟수 초기화, 이벤트 발행
    fun recordLoginFailure()                          // 실패 횟수 증가, 5회 초과 시 LOCKED
    fun changePassword(newPasswordHash: HashedPassword)  // 비밀번호 변경
}
```

**핵심 패턴:**
- Private 생성자 + `create()` / `reconstitute()` 팩토리
- 상태 변경 시 `registerEvent()` 호출
- 실패 가능한 작업은 `Result<T, UserError>` 또는 `Result<T, AuthError>` 반환
- 검증 로직은 도메인 내부에!
- `canLogin()` + `recordLoginSuccess/Failure()` 로 인증 로직이 도메인에 캡슐화됨

### UserStatus.kt (상태 머신)

```kotlin
enum class UserStatus {
    PENDING_VERIFICATION,  // 가입 후 인증 대기
    ACTIVE,                // 정상 사용 가능
    INACTIVE,              // 비활성화 (사용자 요청)
    SUSPENDED,             // 정책 위반으로 정지
    LOCKED,                // 로그인 실패 초과로 잠김 (30분)
    DELETED;               // 소프트 삭제

    fun canLogin(): Boolean = this in listOf(ACTIVE, PENDING_VERIFICATION)
    fun canBeActivated(): Boolean = this in listOf(PENDING_VERIFICATION, INACTIVE)
    fun canBeDeactivated(): Boolean = this == ACTIVE
    fun canBeSuspended(): Boolean = this in listOf(ACTIVE, INACTIVE)
    fun canBeUnlocked(): Boolean = this == LOCKED
}
```

**상태 전이 규칙은 enum 내부에** 정의해서 일관성을 유지해요.
- `canLogin()`: ACTIVE + PENDING_VERIFICATION 모두 로그인 가능 (스펙 요구사항)
- `LOCKED`: 5회 실패 시 자동 잠금, 30분 후 `canLogin()` 호출 시 자동 해제

### UserError.kt (도메인 에러)

```kotlin
sealed interface UserError : DomainError {
    data class NotFound(val userId: UserId) : UserError {
        override val code = "USER_NOT_FOUND"
        override val message = "User not found: ${userId.value}"
    }

    data class DuplicateEmail(val email: Email) : UserError {
        override val code = "USER_DUPLICATE_EMAIL"
        override val message = "Email already exists: ${email.value}"
    }

    data class InvalidStatusTransition(
        val currentStatus: UserStatus,
        val targetStatus: UserStatus,
    ) : UserError {
        override val code = "USER_INVALID_STATUS_TRANSITION"
        override val message = "Cannot transition from $currentStatus to $targetStatus"
    }
    // ...
}
```

**sealed interface**로 정의해서 `when` 분기 시 컴파일러가 모든 케이스를 체크해요.

### AbstractUserCommandService.kt (서비스 템플릿)

```kotlin
abstract class AbstractUserCommandService(
    protected val userRepository: UserRepositoryPort,
    eventPublisher: EventPublisher,
) : AbstractCommandService<User, UserId>(userRepository, eventPublisher) {

    protected fun findUser(userId: UserId): Result<User, UserError> {
        return userRepository.findById(userId)
            ?.let { Result.success(it) }
            ?: Result.failure(UserError.NotFound(userId))
    }
}
```

공통 로직을 템플릿으로 추출해서 중복을 줄여요.

### UserRepositoryAdapter.kt (Port 구현)

```kotlin
@Repository
class UserRepositoryAdapter(
    private val jpaRepository: UserJpaRepository,
    private val mapper: UserMapper,
) : UserRepositoryPort {

    override fun save(user: User): User {
        val entity = jpaRepository.findById(user.id.value)
            .map { mapper.updateEntity(it, user) }
            .orElseGet { mapper.toEntity(user) }
        return mapper.toDomain(jpaRepository.save(entity))
    }

    override fun findById(id: UserId): User? {
        return jpaRepository.findById(id.value)
            .map(mapper::toDomain)
            .orElse(null)
    }
    // ...
}
```

**Mapper**를 통해 Domain ↔ JPA 변환을 완전히 분리해요.

## 코딩 패턴과 주의사항

### DO (반드시 따라야 할 패턴)

| 패턴 | 설명 | 예시 |
|------|------|------|
| **Private 생성자** | Aggregate는 팩토리로만 생성 | `class User private constructor(...)` |
| **Result 반환** | 실패 가능한 작업 | `fun activate(): Result<User, UserError>` |
| **이벤트 등록** | 상태 변경 시 | `registerEvent(UserCreatedEvent(...))` |
| **Value Object 검증** | 생성자에서 검증 | `init { require(value > 0) }` |
| **JpaEntity 접미사** | JPA Entity 클래스명 | `UserJpaEntity` (not `User`) |
| **Mapper 분리** | Domain ↔ JPA 변환 | `UserMapper.toEntity()` / `.toDomain()` |

### DON'T (절대 하지 말아야 할 것)

| 안티패턴 | 문제점 | 올바른 방법 |
|----------|--------|------------|
| `@Entity` in domain | Architecture violation | `adapter/persistence/` 에만 사용 |
| `throw exception` in domain | 암묵적 에러 | `Result.failure()` 사용 |
| `UUID.randomUUID()` | 정렬 불가 | `TsidGenerator.generate()` |
| 직접 생성자 호출 | 이벤트 누락 | `User.create()` 사용 |
| JPA Entity를 API 반환 | 레이어 오염 | DTO 또는 Domain 반환 |

## Dependencies

```kotlin
// build.gradle.kts
dependencies {
    implementation(project(":modules:core"))
    implementation(project(":modules:common"))
    implementation(project(":modules:infrastructure-jpa"))

    // JPA (adapter 레이어에서만!)
    implementation(libs.spring.boot.starter.data.jpa)
}
```

## Testing Guidelines

### 단위 테스트 (domain/)

```kotlin
// UserTest.kt - 프레임워크 의존성 없음!
class UserTest {
    @Test
    fun `신규 사용자는 PENDING_VERIFICATION 상태로 생성되어야 함`() {
        val user = User.create(
            email = Email.of("test@example.com"),
            name = UserName.of("홍", "길동"),
        )

        assertThat(user.status).isEqualTo(UserStatus.PENDING_VERIFICATION)
        assertThat(user.domainEvents()).hasSize(1)
        assertThat(user.domainEvents().first()).isInstanceOf(UserCreatedEvent::class.java)
    }

    @Test
    fun `PENDING 상태에서 활성화 가능해야 함`() {
        val user = User.create(...)
        val result = user.activate()

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()?.status).isEqualTo(UserStatus.ACTIVE)
    }

    @Test
    fun `DELETED 상태에서 활성화 불가능해야 함`() {
        val user = createDeletedUser()
        val result = user.activate()

        assertThat(result.isFailure).isTrue()
        assertThat(result.errorOrNull()).isInstanceOf(UserError.InvalidStatusTransition::class.java)
    }
}
```

### 통합 테스트 (apps/service/)

```kotlin
@SpringBootTest
class UserIntegrationTest : PostgresOnlyIntegrationTemplate() {

    @Autowired
    private lateinit var createUserUseCase: CreateUserUseCase

    @Test
    fun `사용자 생성 및 조회 통합 테스트`() {
        val command = CreateUserCommand(
            email = "test@example.com",
            firstName = "홍",
            lastName = "길동",
        )

        val result = createUserUseCase.execute(command)

        assertThat(result.isSuccess).isTrue()
        // DB 조회 검증...
    }
}
```

## 주의해야 할 점들

| 문제 | 원인 | 해결 |
|------|------|------|
| `reconstitute()` 시 이벤트 발행 | 팩토리 혼동 | DB 복원은 `reconstitute()`, 새 생성은 `create()` |
| `clearDomainEvents()` 누락 | 이벤트 중복 발행 | Service에서 `saveAndPublishEvents()` 사용 |
| Email 대소문자 불일치 | 검증 누락 | `Email.of()` 내부에서 lowercase 변환 |
| 상태 전이 검증 누락 | 직접 status 변경 | `canBeActivated()` 등 검증 메서드 사용 |
| JPA 지연 로딩 문제 | 트랜잭션 범위 | Service에 `@Transactional` 확인 |

## AI 어시스턴트를 위한 교훈

### 교훈 1: create() vs reconstitute() 혼동

**문제 상황**:
- 처음 User 도메인 구현할 때 DB에서 조회한 엔티티를 `create()`로 변환했어요
- 결과: 모든 조회마다 `UserCreatedEvent`가 발생하는 버그!

**시행착오**:
1. 처음: `create()`만 사용 → 이벤트 중복 발행
2. 두 번째: 조건부로 이벤트 등록 → 복잡하고 에러 발생
3. 최종: `reconstitute()` 분리 → 명확한 의도 분리

**올바른 접근**:
```kotlin
// 새로 생성할 때 (이벤트 O)
val newUser = User.create(email, name)

// DB에서 복원할 때 (이벤트 X)
val existingUser = User.reconstitute(id, email, name, status, ...)
```

**기억해야 할 원칙**:
- 팩토리 메서드는 용도별로 분리
- 이름으로 의도를 명확히 표현

### 교훈 2: sealed class vs sealed interface

**문제 상황**:
- UserError를 `sealed class`로 만들었더니 data class 상속이 복잡해짐

**올바른 접근**:
```kotlin
// ❌ sealed class - data class 상속 시 제약
sealed class UserError : DomainError

// ✅ sealed interface - 더 유연한 구현
sealed interface UserError : DomainError {
    data class NotFound(val userId: UserId) : UserError { ... }
}
```

**기억해야 할 원칙**:
- 에러 타입은 `sealed interface` 사용
- 이벤트 타입은 공통 프로퍼티가 있으면 `sealed class` 사용

### 교훈 3: Value Object 검증 위치

**문제 상황**:
- Service에서 이메일 형식 검증을 했더니 여러 곳에서 중복됨

**올바른 접근**:
```kotlin
// ❌ Service에서 검증
class CreateUserService {
    fun execute(command: CreateUserCommand) {
        if (!isValidEmail(command.email)) throw ... // 중복!
    }
}

// ✅ Value Object에서 검증
@JvmInline
value class Email(override val value: String) : SingleValueObject<String> {
    init {
        require(value.matches(EMAIL_REGEX)) { "Invalid email: $value" }
    }
}
```

**기억해야 할 원칙**:
- 검증은 Value Object 생성 시점에 한 번만
- "Always Valid" 원칙 - 생성된 객체는 항상 유효

### 교훈 4: User.create() 시그니처 변경 시 하위 호환성

**문제 상황**:
- 인증 필드(`passwordHash`, `role` 등)를 User에 추가하면서 `create()`와 `reconstitute()` 시그니처가 변경됨
- 기존 `CreateUserService`, `UserTest`, `UserMapper` 등이 모두 컴파일 에러 발생

**해결**:
1. `reconstitute()`의 인증 필드에 기본값 부여: `role = UserRole.USER`, `failedLoginAttempts = 0`, `lockedUntil = null`
2. `create()`의 `passwordHash`는 필수 - 기존 테스트에서 `HashedPassword.dummy()` 사용
3. `CreateUserService`에 `PasswordEncoderPort` 의존성 추가
4. `UserServiceConfig` Bean 정의 업데이트

**기억해야 할 원칙**:
- Aggregate에 필드 추가 시 `reconstitute()`는 기본값으로 하위 호환
- 테스트 헬퍼에 `HashedPassword.dummy()` 활용
- `UserMapper.toDomain()`도 반드시 함께 수정

### 교훈 5: UseCase 인터페이스의 메서드 이름은 execute()

**문제 상황**:
- 인증 서비스를 `override fun invoke()`로 작성 → 컴파일 에러

**올바른 접근**:
```kotlin
// ❌ invoke() - UseCase 인터페이스에 없음
override fun invoke(command: AuthenticateCommand): Result<...>

// ✅ execute() - UseCase 인터페이스에 정의됨
override fun execute(command: AuthenticateCommand): Result<...>
```

### 교훈 6: canLogin() 변경으로 기존 테스트 깨짐

**문제 상황**:
- `canLogin()`이 `ACTIVE`만 허용 → `ACTIVE + PENDING_VERIFICATION` 허용으로 변경
- 기존 `UserTest.recordLogin()` 테스트 중 `PENDING_VERIFICATION에서 실패해야 함` 테스트가 깨짐

**해결**:
- 테스트를 `should fail when not ACTIVE` → `should record login when PENDING_VERIFICATION` + `should fail when INACTIVE`로 분리

## 인증 시스템 아키텍처 (Member C)

```
┌─────────────────────────────────────────────────────────────┐
│                      Web Layer (apps/service)               │
│  AuthController → AuthenticateUseCase / RefreshTokenUseCase │
│  JwtAuthenticationFilter → TokenProviderPort                │
│  SecurityConfig (endpoint 보안 설정)                         │
├─────────────────────────────────────────────────────────────┤
│                    Application Layer                         │
│  AuthenticateService  → PasswordEncoderPort + TokenProvider │
│  RefreshTokenService  → TokenProviderPort + RefreshTokenCache│
│  LogoutService        → RefreshTokenCachePort               │
├─────────────────────────────────────────────────────────────┤
│                     Domain Layer (순수 Kotlin)               │
│  User (canLogin, recordLoginSuccess/Failure, changePassword)│
│  RefreshToken (create, rotateFrom, isExpired)               │
│  AuthError (InvalidCredentials, AccountLocked, ...)         │
├─────────────────────────────────────────────────────────────┤
│                    Adapter Layer                             │
│  Argon2PasswordEncoderAdapter → PasswordEncoderPort         │
│  JwtTokenProviderAdapter      → TokenProviderPort           │
│  RedisRefreshTokenCacheAdapter → RefreshTokenCachePort      │
└─────────────────────────────────────────────────────────────┘
```

### 보안 테스트 매핑 (SEC-XX → 파일)

| SEC ID | 시나리오 | 관련 파일 |
|--------|----------|-----------|
| SEC-01 | 평문 비밀번호 저장 금지 | `Argon2PasswordEncoderAdapterTest` |
| SEC-04,05 | User Enumeration 방지 | `AuthenticateServiceTest`, `AuthError.InvalidCredentials` |
| SEC-06 | 5회 실패 → 계정 잠금 | `UserAuthTest.recordLoginFailure()` |
| SEC-07 | 잠긴 계정 로그인 거부 | `UserAuthTest.canLogin()` |
| SEC-08 | 30분 후 자동 해제 | `UserAuthTest.canLogin()` |
| SEC-09 | 만료된 Access Token | `JwtTokenProviderAdapterTest` |
| SEC-10 | 조작된 서명 | `JwtTokenProviderAdapterTest` |
| SEC-11 | None 알고리즘 공격 | `JwtTokenProviderAdapterTest` |
| SEC-13 | Token Rotation | `RefreshTokenServiceTest` |
| SEC-14 | Replay Attack 방어 | `RefreshTokenServiceTest` |
| SEC-16 | API 응답 마스킹 | `MaskingUtilsTest` |

## 변경 히스토리

| 날짜 | 변경 내용 | 영향 |
|------|----------|------|
| 2025-01-18 | AGENTS.md 초기 작성 | 문서화 |
| 2026-02-09 | Member C 인증 시스템 추가 | 인증 VO/에러/이벤트/포트/서비스/어댑터 |

## 관련 문서

- [Root AGENTS.md](../../../agents.md) - 전체 프로젝트 가이드
- [modules/core/AGENTS.md](../../core/AGENTS.md) - 헥사고날 추상화
- [modules/common/AGENTS.md](../../common/AGENTS.md) - 공통 유틸리티
- [docs/adr/0001-hexagonal-architecture.md](../../../docs/adr/0001-hexagonal-architecture.md) - 아키텍처 결정
