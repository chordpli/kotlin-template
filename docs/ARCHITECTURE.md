# Kotlin Template 프로젝트 아키텍처 가이드

> 🎯 **대상 독자**: 3년차 백엔드 개발자
>
> 이 문서는 헥사고날 아키텍처 기반 Kotlin/Spring Boot 템플릿 프로젝트의 구조와 설계 원칙을 설명합니다.

---

## 📋 목차

1. [프로젝트 개요](#1-프로젝트-개요)
2. [기술 스택](#2-기술-스택)
3. [모듈 구조](#3-모듈-구조)
4. [헥사고날 아키텍처](#4-헥사고날-아키텍처)
5. [핵심 패턴들](#5-핵심-패턴들)
6. [데이터 흐름](#6-데이터-흐름)
7. [도메인 모델링](#7-도메인-모델링)
8. [확장 가이드](#8-확장-가이드)
9. [테스트 전략](#9-테스트-전략)

---

## 1. 프로젝트 개요

### 1.1 이 프로젝트가 해결하는 문제

실무에서 자주 마주치는 문제들이 있죠:

- **스파게티 코드**: 비즈니스 로직이 Controller, Service, Repository에 흩어져 있음
- **테스트 어려움**: 데이터베이스 없이는 비즈니스 로직 테스트가 불가능
- **프레임워크 종속**: Spring을 바꾸면 모든 코드를 다시 작성해야 함
- **ID 충돌**: UUID는 너무 길고, Auto Increment는 분산 환경에서 문제

이 템플릿은 **헥사고날 아키텍처**를 통해 이러한 문제들을 해결합니다.

### 1.2 핵심 설계 원칙

```
┌─────────────────────────────────────────────────────────────┐
│  "도메인 로직은 외부 세계를 모른다"                              │
│                                                             │
│  • 도메인 → 인프라 의존 ❌                                     │
│  • 인프라 → 도메인 의존 ✅                                     │
│  • 프레임워크는 도메인 밖에서                                    │
└─────────────────────────────────────────────────────────────┘
```

---

## 2. 기술 스택

### 2.1 핵심 기술

| 범주 | 기술 | 버전 | 선택 이유 |
|------|-----|------|----------|
| 언어 | Kotlin | 2.3.0 | 타입 안전성, 간결한 문법, null 안전 |
| 프레임워크 | Spring Boot | 3.5.6 | 생산성, 생태계, 커뮤니티 |
| JDK | Java | 24 | 최신 기능, 성능 향상 |
| ORM | Hibernate | 6.6.4 | JPA 표준, 성숙한 생태계 |
| 빌드 | Gradle (Kotlin DSL) | 9.x | 타입 안전 빌드 스크립트 |

### 2.2 주요 라이브러리

```kotlin
// 📦 gradle/libs.versions.toml에서 버전 관리

// ID 생성 - UUID 대신 TSID 사용
hypersistence-tsid = "2.1.2"    // 64비트 시간순 정렬 ID

// 이벤트 표준 - CloudEvents 1.0
cloudevents-core = "4.0.1"      // CNCF 표준 이벤트 포맷

// 코드 품질
ktlint = "1.5.0"                // Kotlin 린터
detekt = "2.0.0-alpha.1"        // 정적 분석
```

### 2.3 왜 TSID인가? (UUID vs TSID)

```
┌────────────────────────────────────────────────────────────────┐
│  UUID                           TSID                           │
│  ─────                          ────                           │
│  128비트 (32자)                  64비트 (13자)                   │
│  랜덤 → 인덱스 파편화             시간순 → 인덱스 최적화            │
│  정렬 불가                       생성 순서대로 정렬                │
│                                                                │
│  예시:                                                          │
│  UUID: 550e8400-e29b-41d4-a716-446655440000                    │
│  TSID: 0HZGWA2FCGT7X (13자)                                    │
└────────────────────────────────────────────────────────────────┘
```

**실무 장점:**
- DB 인덱스 성능 향상 (B+Tree에 순차 삽입)
- URL에 사용하기 적합한 짧은 길이
- 대략적인 생성 시간을 ID에서 유추 가능

---

## 3. 모듈 구조

### 3.1 멀티 모듈 구성

```
kotlin-template/
├── 📁 apps/                    # 실행 가능한 애플리케이션
│   ├── 📁 service/             # REST API (Spring Boot) - 포트 8080
│   └── 📁 admin/               # Admin Portal (Spring Boot) - 포트 8081
│
├── 📁 modules/                 # 라이브러리 모듈
│   ├── 📁 common/              # 공통 유틸리티 (순수 Kotlin)
│   ├── 📁 infrastructure-jpa/          # JPA 공통 (Auditing, BaseEntity)
│   ├── 📁 core/                # 헥사고날 핵심 추상화
│   ├── 📁 infrastructure/      # 공통 인프라 (Outbox, Saga)
│   ├── 📁 infrastructure-kafka/# Kafka 메시징 어댑터
│   ├── 📁 infrastructure-redis/# Redis 캐싱 어댑터
│   ├── 📁 test-fixtures/       # 테스트 지원 (TestContainers)
│   └── 📁 domains/             # 비즈니스 도메인 모듈
│       └── 📁 user/            # User 도메인 (예제)
│
└── 📁 gradle/
    ├── 📁 plugins/             # 커스텀 Gradle 플러그인
    └── 📄 libs.versions.toml   # 버전 카탈로그
```

**앱 모듈 패키지 네이밍 규칙**
```
앱 이름이 패키지에 반영됨:
├── apps/service/  → com.template.service/
├── apps/admin/    → com.template.admin/
└── apps/batch/    → com.template.batch/   (미래)

이 규칙의 장점:
• 멀티 앱 환경에서 명확한 네임스페이스
• 확장 시 일관된 패턴 유지
• 도메인 모듈(com.template.user)과 앱 모듈의 구분 명확
```

### 3.2 모듈 의존성 규칙

```
            ┌──────────────┐     ┌──────────────┐
            │apps/service  │     │ apps/admin   │  ← 실행 진입점들
            └──────┬───────┘     └──────┬───────┘
                   │                    │
                   └──────────┬─────────┘
                              │
            ┌─────────────────┼─────────────────┐
            ▼                 ▼                 ▼
      ┌──────────┐    ┌──────────────┐   ┌──────────────┐
      │   user   │    │infrastructure│   │    core      │
      └────┬─────┘    └──────┬───────┘   └──────┬───────┘
           │                 │                  │
           └─────────────────┴─────────┬────────┘
                                       ▼
                                ┌──────────┐
                                │  common  │  ← 순수 Kotlin
                                └──────────┘
```

### 3.3 각 모듈의 역할

| 모듈 | 역할 | 의존성 | 프레임워크 |
|------|-----|-------|-----------|
| `common` | ID 생성, 페이지네이션, 예외 | 없음 | 순수 Kotlin |
| `infrastructure-jpa` | JPA Auditing, BaseEntity | common | Spring Data |
| `core` | 헥사고날 추상화 (Port, UseCase, EventStore) | common | 순수 Kotlin |
| `infrastructure` | Outbox, Saga, 공통 어댑터 | core | Spring |
| `infrastructure-kafka` | Kafka Producer/Consumer | core | Spring Kafka |
| `infrastructure-redis` | Redis 캐싱, 세션 | core | Spring Data Redis |
| `test-fixtures` | TestContainers, 테스트 픽스처 | core | TestContainers |
| `domains/user` | User 도메인 전체 구현 | core, infrastructure | Spring |
| `service` | REST API 컨트롤러, 설정 | 모든 모듈 | Spring Boot |
| `admin` | Admin 관리 포털 | 모든 모듈 | Spring Boot |

---

## 4. 헥사고날 아키텍처

### 4.1 왜 헥사고날인가?

기존 레이어드 아키텍처의 문제:
```
❌ Controller → Service → Repository
   └── 모든 계층이 DB 구조에 종속
   └── Service에 비즈니스 로직 + DB 로직 혼재
   └── 테스트하려면 반드시 DB 필요
```

헥사고날 아키텍처의 해결책:
```
✅ Adapter → Port ← Domain → Port ← Adapter
   └── 도메인이 중심, 외부 의존성 없음
   └── 비즈니스 로직은 순수 Kotlin
   └── 테스트에서 Adapter만 교체하면 끝
```

### 4.2 Port와 Adapter 이해하기

```
┌─────────────────────────────────────────────────────────────────┐
│                         DOMAIN CORE                             │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │                      Business Logic                      │   │
│  │           (User, UserName, Email, UserStatus)           │   │
│  └─────────────────────────────────────────────────────────┘   │
│                              │                                  │
│       ┌──────────────────────┼──────────────────────┐          │
│       ▼                      ▼                      ▼          │
│  ┌─────────┐           ┌──────────┐          ┌────────────┐   │
│  │  Input  │           │  UseCase │          │   Output   │   │
│  │  Port   │           │          │          │   Port     │   │
│  │(Command │◄──────────│(Service) │─────────►│(Repository │   │
│  │ Query)  │           │          │          │ Publisher) │   │
│  └────▲────┘           └──────────┘          └─────▲──────┘   │
│       │                                            │           │
└───────┼────────────────────────────────────────────┼───────────┘
        │                                            │
┌───────┴───────┐                          ┌────────┴────────┐
│ Input Adapter │                          │ Output Adapter  │
│ (Controller)  │                          │ (JPA Repository)│
│📍apps/service │                          │ 📍 modules/user │
│📍apps/admin   │                          │                 │
└───────────────┘                          └─────────────────┘
        ▲                                            │
        │                                            ▼
   [HTTP 요청]                                  [Database]
```

### 4.3 Input vs Output Adapter 위치

```
핵심 원칙: 도메인 모듈은 프레임워크에 독립적이어야 한다
─────────────────────────────────────────────────────

Input Adapter (Controller)     → apps/service/      (서비스 API)
                               → apps/admin/        (관리자 포털)
Output Adapter (JPA Repository) → modules/user/     (Spring Data 의존)

왜 Output Adapter는 모듈에?
→ DB 어댑터는 도메인과 1:1 관계, 다른 앱에서도 동일하게 사용
→ Repository 변경 시 한 곳만 수정

왜 Input Adapter는 apps에?
→ REST, GraphQL, gRPC 등 다양한 입력 방식 가능
→ 앱마다 다른 컨트롤러 필요 (service vs admin)
→ 도메인 모듈을 Spring Web에 비의존적으로 유지
```

### 4.3 코드로 보는 Port

**Input Port (Use Case 인터페이스)**
```kotlin
// modules/core/.../UseCase.kt

// Command: 상태를 변경하는 요청
interface Command
interface UseCase<in C : Command, out R> {
    fun execute(command: C): R
}

// Query: 데이터를 조회하는 요청 (부수 효과 없음)
interface Query
interface QueryUseCase<in Q : Query, out R> {
    fun execute(query: Q): R
}
```

**Output Port (Repository 인터페이스)**
```kotlin
// modules/core/.../Repository.kt

interface Repository<T : AggregateRoot, ID> {
    fun save(aggregate: T): T
    fun findById(id: ID): T?
    fun existsById(id: ID): Boolean
    fun deleteById(id: ID)
    fun findAll(): List<T>
}

// 커서 기반 페이지네이션 지원
interface CursorPagingRepository<T : AggregateRoot, ID> : ExtendedRepository<T, ID> {
    fun findAllWithCursor(request: CursorRequest): CursorPage<T>
}
```

### 4.4 코드로 보는 Adapter

**Input Adapter (Controller)**
```kotlin
// modules/user/.../UserController.kt

@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val createUserUseCase: CreateUserUseCase,  // Port에 의존 (구현체 아님!)
    private val getUserByIdUseCase: GetUserByIdUseCase,
) {
    @PostMapping
    fun createUser(@Valid @RequestBody request: CreateUserRequest): UserResponse {
        // DTO → Command 변환
        val user = createUserUseCase.execute(
            CreateUserCommand(
                email = request.email,
                firstName = request.firstName,
                lastName = request.lastName,
            )
        )
        // Domain → DTO 변환
        return UserResponse.from(user)
    }
}
```

**Output Adapter (Repository 구현체)**
```kotlin
// modules/user/.../UserRepositoryAdapter.kt

@Repository
class UserRepositoryAdapter(
    private val jpaRepository: UserJpaRepository,  // Spring Data JPA
    private val mapper: UserMapper,
) : UserRepositoryPort {

    override fun save(aggregate: User): User {
        val entity = mapper.toEntity(aggregate)
        val savedEntity = jpaRepository.save(entity)
        return mapper.toDomain(savedEntity)  // JPA Entity → Domain 변환
    }

    override fun findById(id: UserId): User? =
        jpaRepository.findByIdOrNull(id.value)?.let { mapper.toDomain(it) }
}
```

---

## 5. 핵심 패턴들

### 5.1 TSID (Time-Sorted ID)

**생성기 구현**
```kotlin
// modules/common/.../Tsid.kt

object TsidGenerator {
    private val factory: TSID.Factory = TSID.Factory.builder()
        .withNodeBits(10)  // 최대 1024개 노드 지원
        .build()

    fun generate(): Long = factory.generate().toLong()

    // TSID에서 타임스탬프 추출 (디버깅용)
    fun getTimestamp(id: Long): Long = TSID.from(id).instant.toEpochMilli()
}
```

**Value Object로 타입 안전하게 사용**
```kotlin
// modules/user/.../UserId.kt

@JvmInline  // 런타임 오버헤드 없음
value class UserId(override val value: Long) : SingleValueObject<Long> {
    init {
        require(value > 0) { "UserId must be positive" }
    }

    companion object {
        fun generate(): UserId = UserId(TsidGenerator.generate())
        fun from(value: Long): UserId = UserId(value)
    }
}
```

### 5.2 RFC 7807 Problem Details

**표준 에러 응답 형식**
```json
{
  "type": "https://api.template.com/errors/user-not-found",
  "title": "User Not Found",
  "status": 404,
  "detail": "User not found with ID: 123456789",
  "errorCode": "USER_NOT_FOUND",
  "timestamp": "2024-01-15T10:30:00Z"
}
```

**구현**
```kotlin
// apps/service/.../GlobalExceptionHandler.kt

@RestControllerAdvice
class GlobalExceptionHandler : ResponseEntityExceptionHandler() {

    @ExceptionHandler(UserNotFoundException::class)
    fun handleUserNotFound(ex: UserNotFoundException): ProblemDetail =
        ProblemDetail.forStatus(HttpStatus.NOT_FOUND).apply {
            type = URI.create("$ERROR_TYPE_BASE/user-not-found")
            title = "User Not Found"
            detail = ex.message
            setProperty("errorCode", ex.errorCode)
            setProperty("timestamp", Instant.now())
        }
}
```

### 5.3 CloudEvents 1.0

**도메인 이벤트 표준화**
```kotlin
// modules/core/.../DomainEvent.kt

interface DomainEvent {
    val eventId: Long           // TSID
    val occurredAt: Instant     // 발생 시각
    val aggregateType: String   // "User"
    val aggregateId: String     // "123456789"
    val eventType: String       // "com.template.user.user-created"
    val source: URI             // "/api/v1/users/123456789"

    fun toCloudEvent(data: Any? = null): CloudEvent
}
```

**CloudEvents JSON 형식**
```json
{
  "specversion": "1.0",
  "id": "123456789012345",
  "source": "/api/v1/users/123456789",
  "type": "com.template.user.user-created",
  "subject": "123456789",
  "time": "2024-01-15T10:30:00Z",
  "datacontenttype": "application/json",
  "data": {
    "email": "user@example.com",
    "firstName": "John",
    "lastName": "Doe"
  }
}
```

### 5.4 커서 기반 페이지네이션

**오프셋 vs 커서 비교**
```
오프셋 방식 (❌ 비추천)
─────────────────────
SELECT * FROM users ORDER BY id LIMIT 20 OFFSET 10000
  └── 10,000개를 읽고 버림 (성능 저하)
  └── 중간에 데이터 삭제되면 결과 꼬임

커서 방식 (✅ 추천)
─────────────────
SELECT * FROM users WHERE id > 12345 ORDER BY id LIMIT 20
  └── 인덱스로 바로 점프
  └── 데이터 변경에도 안정적
```

**API 응답 형식**
```json
{
  "data": [...],
  "pagination": {
    "hasNext": true,
    "hasPrevious": true,
    "nextCursor": "0HZGWA2FCGT8X",
    "previousCursor": "0HZGWA2FCGT7X",
    "limit": 20,
    "total": null
  }
}
```

---

## 6. 데이터 흐름

### 6.1 사용자 생성 요청 흐름

```
HTTP POST /api/v1/users
         │
         ▼
┌─────────────────────────────────────────────────────────┐
│ 1️⃣ UserController (Input Adapter)                       │
│    - CreateUserRequest DTO 수신                          │
│    - @Valid로 입력값 검증                                  │
│    - CreateUserCommand 생성                              │
└─────────────────────────────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────────────────────────────┐
│ 2️⃣ CreateUserService (Use Case 구현체)                   │
│    - Email 중복 확인 (Repository Port 통해)               │
│    - User.create() 호출                                  │
│    - UserCreatedEvent 발행                               │
└─────────────────────────────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────────────────────────────┐
│ 3️⃣ User Domain (순수 비즈니스 로직)                       │
│    - TSID 기반 UserId 생성                               │
│    - Email, UserName 값 객체로 검증                       │
│    - UserCreatedEvent 등록                               │
└─────────────────────────────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────────────────────────────┐
│ 4️⃣ UserRepositoryAdapter (Output Adapter)               │
│    - Domain → JpaEntity 변환                             │
│    - JPA로 저장                                          │
│    - JpaEntity → Domain 변환                             │
└─────────────────────────────────────────────────────────┘
         │
         ▼
     Database
```

### 6.2 코드로 따라가기

```kotlin
// 1️⃣ Controller - HTTP 요청 수신
@PostMapping
fun createUser(@Valid @RequestBody request: CreateUserRequest): UserResponse {
    val user = createUserUseCase.execute(
        CreateUserCommand(email = request.email, firstName = request.firstName, lastName = request.lastName)
    )
    return UserResponse.from(user)
}

// 2️⃣ Service - 비즈니스 로직 조율
@Service
class CreateUserService(
    private val userRepository: UserRepositoryPort,
    private val eventPublisher: EventPublisher,
) : CreateUserUseCase {
    override fun execute(command: CreateUserCommand): User {
        val email = Email.of(command.email)

        // 중복 체크
        if (userRepository.existsByEmail(email)) {
            throw DuplicateEmailException(email)
        }

        // 도메인 객체 생성 (여기서 이벤트가 등록됨)
        val user = User.create(
            email = email,
            name = UserName.of(command.firstName, command.lastName),
        )

        // 저장
        val savedUser = userRepository.save(user)

        // 이벤트 발행
        eventPublisher.publishAll(savedUser.domainEvents())
        savedUser.clearDomainEvents()

        return savedUser
    }
}

// 3️⃣ Domain - 순수 비즈니스 로직
class User private constructor(...) : AbstractAggregateRoot() {
    companion object {
        fun create(email: Email, name: UserName): User {
            val user = User(
                id = UserId.generate(),  // TSID 생성
                _email = email,
                _name = name,
                _status = UserStatus.PENDING_VERIFICATION,
                _lastLoginAt = null,
                createdAt = Instant.now(),
            )

            // 도메인 이벤트 등록
            user.registerEvent(UserCreatedEvent(userId = user.id, email = email, ...))

            return user
        }
    }
}

// 4️⃣ Adapter - 영속성 처리
@Repository
class UserRepositoryAdapter(...) : UserRepositoryPort {
    override fun save(aggregate: User): User {
        val entity = mapper.toEntity(aggregate)  // Domain → JPA Entity
        val savedEntity = jpaRepository.save(entity)
        return mapper.toDomain(savedEntity)       // JPA Entity → Domain
    }
}
```

---

## 7. 도메인 모델링

### 7.1 Aggregate Root 패턴

```kotlin
// 핵심 개념: Aggregate Root만이 외부와 소통

// ✅ 올바른 접근
val user = userRepository.findById(userId)  // User(Aggregate Root)만 조회
user.changeEmail(newEmail)                   // User를 통해 Email 변경

// ❌ 잘못된 접근
val email = emailRepository.findByUserId(userId)  // Email만 따로 조회 금지!
email.value = "new@email.com"                      // 직접 변경 금지!
```

### 7.2 Value Object

```kotlin
// 불변 + 동등성 기준 = 값 객체

@JvmInline
value class Email(override val value: String) : SingleValueObject<String> {
    init {
        require(value.isNotBlank()) { "Email cannot be blank" }
        require(value.matches(EMAIL_REGEX)) { "Invalid email format" }
    }

    companion object {
        private val EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$".toRegex()
        fun of(value: String): Email = Email(value.trim().lowercase())
    }
}
```

**왜 value class인가?**
```kotlin
// 컴파일 시
val email = Email("test@example.com")

// 런타임 시 (JVM)
// Email 클래스 인스턴스 생성 없이 String만 사용됨
val email = "test@example.com"  // 오버헤드 제로!
```

### 7.3 도메인 예외

```kotlin
// 도메인 규칙 위반은 명시적 예외로

sealed class UserDomainException(errorCode: String, message: String) : BusinessException(errorCode, message)

class UserNotFoundException(userId: UserId) : UserDomainException(
    errorCode = "USER_NOT_FOUND",
    message = "User not found with ID: ${userId.value}",
)

class InvalidStatusTransitionException(from: UserStatus, to: UserStatus) : UserDomainException(
    errorCode = "INVALID_STATUS_TRANSITION",
    message = "Cannot transition from $from to $to",
)
```

### 7.4 상태 전이 (State Machine)

```kotlin
enum class UserStatus {
    PENDING_VERIFICATION,
    ACTIVE,
    INACTIVE,
    SUSPENDED,
    DELETED;

    fun canBeActivated(): Boolean = this == PENDING_VERIFICATION || this == INACTIVE
    fun canBeDeactivated(): Boolean = this == ACTIVE
    fun canBeSuspended(): Boolean = this == ACTIVE
    fun canLogin(): Boolean = this == ACTIVE
}
```

```
상태 전이 다이어그램
──────────────────

       ┌─────────────────────────────────────┐
       │                                     │
       ▼                                     │
┌──────────────────┐     activate()    ┌────┴────┐
│ PENDING_         │ ─────────────────►│  ACTIVE │
│ VERIFICATION     │                   └────┬────┘
└──────────────────┘                        │
                                     deactivate()│  suspend()
                                            │         │
                                            ▼         ▼
                                    ┌──────────┐ ┌──────────┐
                                    │ INACTIVE │ │SUSPENDED │
                                    └────┬─────┘ └──────────┘
                                         │
                                   activate()
                                         │
                                         ▼
                                    ┌─────────┐
                                    │  ACTIVE │
                                    └─────────┘
```

---

## 8. 확장 가이드

### 8.1 새 도메인 모듈 추가하기

**1단계: 모듈 생성**
```bash
mkdir -p modules/order/src/main/kotlin/com/template/order
```

**2단계: settings.gradle.kts 수정**
```kotlin
include("modules:order")  // 추가
```

**3단계: build.gradle.kts 생성**
```kotlin
// modules/order/build.gradle.kts
plugins {
    id("template.library-conventions")  // 공통 설정 적용
}

dependencies {
    implementation(projects.modules.core)
    implementation(projects.modules.common)
    implementation(projects.modules.infrastructure)
}
```

### 8.2 새 Aggregate 생성하기

**도메인 폴더 구조**
```
modules/order/src/main/kotlin/com/template/order/
├── domain/
│   ├── model/
│   │   └── Order.kt            # Aggregate Root
│   ├── vo/
│   │   ├── OrderId.kt          # ID Value Object
│   │   ├── OrderStatus.kt      # 상태 enum
│   │   └── Money.kt            # 금액 Value Object
│   ├── event/
│   │   └── OrderEvent.kt       # 도메인 이벤트
│   └── exception/
│       └── OrderException.kt   # 도메인 예외
│
├── application/
│   ├── port/
│   │   ├── input/              # Command, Query, UseCase
│   │   └── output/             # Repository Port
│   ├── dto/
│   │   └── OrderDto.kt         # Request/Response DTO
│   └── service/
│       └── OrderServices.kt    # UseCase 구현체들
│
└── adapter/
    ├── input/
    │   └── web/
    │       └── OrderController.kt
    └── output/
        └── persistence/
            ├── OrderJpaEntity.kt
            ├── OrderJpaRepository.kt
            ├── OrderMapper.kt
            └── OrderRepositoryAdapter.kt
```

### 8.3 새 UseCase 추가하기

```kotlin
// 1. Command 정의
data class PlaceOrderCommand(
    val customerId: Long,
    val items: List<OrderItemCommand>,
) : Command

// 2. UseCase 인터페이스 정의
interface PlaceOrderUseCase : UseCase<PlaceOrderCommand, Order>

// 3. Service 구현
@Service
@Transactional
class PlaceOrderService(
    private val orderRepository: OrderRepositoryPort,
    private val eventPublisher: EventPublisher,
) : PlaceOrderUseCase {
    override fun execute(command: PlaceOrderCommand): Order {
        val order = Order.place(
            customerId = CustomerId.from(command.customerId),
            items = command.items.map { /* 변환 */ },
        )

        val savedOrder = orderRepository.save(order)

        eventPublisher.publishAll(savedOrder.domainEvents())
        savedOrder.clearDomainEvents()

        return savedOrder
    }
}
```

---

## 9. 테스트 전략

### 9.1 테스트 피라미드

```
                    ┌─────────────┐
                    │     E2E     │  ← 소수 (Full Stack)
                    ├─────────────┤
                 ┌──┴─────────────┴──┐
                 │   통합 테스트       │  ← TestContainers
                 ├───────────────────┤
        ┌────────┴───────────────────┴────────┐
        │           단위 테스트                 │  ← 다수 (빠름)
        └─────────────────────────────────────┘
```

### 9.2 TestContainers 통합 테스트

**지원하는 컨테이너**

| 컨테이너 | 버전 | 용도 |
|---------|------|------|
| PostgreSQL | 15 | 영속성 테스트 |
| Redis | 7 | 캐싱/세션 테스트 |
| Kafka | Confluent 7.6 | 이벤트 테스트 |

**싱글톤 패턴** - 테스트 간 컨테이너 재사용으로 빠른 실행

```kotlin
// 단일 인프라 테스트
@SpringBootTest
class UserRepositoryIntegrationTest : PostgresOnlyIntegrationTemplate() {
    @Autowired lateinit var userRepository: UserRepository

    @Test
    fun `should save and find user`() {
        val user = UserBuilder.create()
        val saved = userRepository.save(user)

        val found = userRepository.findById(saved.id)
        found shouldNotBe null
    }
}

// 전체 인프라 테스트 (DB + Redis + Kafka)
@SpringBootTest
class OrderFlowIntegrationTest : FullStackIntegrationTemplate() {
    // PostgreSQL, Redis, Kafka 모두 자동 시작
}
```

### 9.3 이벤트 테스트 픽스처

```kotlin
// 이벤트 캡처 및 검증
private val eventCaptor = EventCaptor<UserCreatedEvent>()

@Test
fun `should capture user created event`() {
    // When
    publishUserCreatedEvent(userId)

    // Then
    eventCaptor.awaitEvent(timeout = Duration.ofSeconds(5)) {
        it.userId shouldBe userId
    }
}

// 이벤트 발행 모의 객체
private val mockPublisher = MockEventPublisher()

@Test
fun `should publish user created event`() {
    // When
    userService.createUser(command)

    // Then
    mockPublisher.shouldHavePublished<UserCreatedEvent> {
        it.email shouldBe command.email
    }
}
```

### 9.4 아키텍처 테스트 (ArchUnit)

```kotlin
@ArchTest
val `도메인 모델은 인프라에 의존하지 않아야 함` = rule {
    classes()
        .that().resideInAPackage("..domain..")
        .should().onlyDependOnClassesThat()
        .resideInAnyPackage("..domain..", "java..", "kotlin..")
}

@ArchTest
val `애플리케이션 서비스는 UseCase 인터페이스를 구현해야 함` = rule {
    classes()
        .that().haveSimpleNameEndingWith("Service")
        .and().resideInAPackage("..application.service..")
        .should().implement(UseCase::class.java)
}
```

**검증 항목**:
- ✅ 도메인 모델 격리 (인프라 의존 금지)
- ✅ 포트/어댑터 방향성 (의존성 역전)
- ✅ 계층 간 의존성 규칙
- ✅ 네이밍 컨벤션 (Service, Repository, Controller)

---

## 📚 참고 자료

### 아키텍처
- [Hexagonal Architecture by Alistair Cockburn](https://alistair.cockburn.us/hexagonal-architecture/)
- [Clean Architecture by Uncle Bob](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)

### 표준 스펙
- [RFC 7807 - Problem Details](https://www.rfc-editor.org/rfc/rfc7807)
- [CloudEvents 1.0 Specification](https://cloudevents.io/)
- [TSID - Time-Sorted ID](https://github.com/f4b6a3/tsid-creator)

### DDD
- [Domain-Driven Design by Eric Evans](https://www.domainlanguage.com/ddd/)
- [Implementing DDD by Vaughn Vernon](https://www.informit.com/store/implementing-domain-driven-design-9780321834577)

---

## 💬 FAQ

**Q: 왜 Service가 아니라 UseCase라고 부르나요?**
> A: "Service"는 너무 모호해요. 어떤 서비스? 도메인 서비스? 인프라 서비스?
> UseCase는 "이 시스템이 뭘 할 수 있는지"를 명확하게 표현합니다.
> `CreateUserUseCase`, `GetUserByIdUseCase` - 이름만 봐도 무슨 일을 하는지 알 수 있죠.

**Q: 매번 Mapper로 변환하는 게 귀찮은데요?**
> A: 맞아요, 초기에는 보일러플레이트처럼 느껴집니다. 하지만 이 분리 덕분에:
> - JPA 엔티티 구조가 바뀌어도 도메인은 그대로
> - 도메인 로직 테스트할 때 JPA 필요 없음
> - DB 마이그레이션이 도메인에 영향 안 줌
>
> 프로젝트가 커질수록 이 분리의 가치를 느끼게 됩니다.

**Q: 단순 CRUD에도 이 구조가 필요한가요?**
> A: 솔직히 단순 CRUD만 있다면 과합니다. 하지만 현실에서 "단순 CRUD"로 남는 프로젝트는 거의 없어요.
> 비즈니스가 복잡해지기 시작하면 이미 늦습니다. 처음부터 확장 가능한 구조로 시작하세요.

---

> 📝 **문서 작성일**: 2024년 1월
>
> **질문이나 피드백**: 이 템플릿을 사용하면서 궁금한 점이 있으면 언제든 물어보세요!
