---
name: implement
description: "Implements code following TodoList and Hexagonal Architecture patterns. Use when ready to write actual code after planning phase. Triggers: 구현 시작, 코드 작성, implement, PR 구현, coding, 개발 시작"
---

# Implement Skill (코드 구현)

TodoList 기반으로 Hexagonal Architecture 패턴에 따라 코드를 구현합니다.

> ⚠️ **TDD 필수**: 테스트 먼저 작성 → 구현 → 리팩토링

## Quick Start

```bash
# 1. TodoList 확인
cat docs/{domain}/{feature}/TODOLIST.md

# 2. 참조 구현 확인
ls modules/domains/user/

# 3. 레이어 순서대로 구현
#    Domain → Entity → Repository → Service → DTO → Controller

# 4. 검증
./gradlew :modules:domains:{domain}:compileKotlin --warning-mode all
```

## 📥 이전 Skill에서 받을 정보

`/todolist`에서 전달받아야 할 정보:
- `docs/{domain}/{feature}/TODOLIST.md` 위치
- 현재 PR 번호 및 Focus 영역
- 의존성 (이전 PR 완료 여부)

## 언제 사용하나요?

| 상황 | 이 skill? | 대안 |
|------|----------|------|
| TodoList 완료, 코드 작성 시작 | ✅ | - |
| 설계/분석 필요 | ❌ | `/design` |
| API 스펙 미정 | ❌ | `/techspec` |
| 작업 분해 필요 | ❌ | `/todolist` |
| DB 스키마 미정 | ❌ | `/ddl` |

## 구현 순서 (Hexagonal Architecture)

```
1. Domain Model   → 순수 Kotlin, 비즈니스 로직
2. JPA Entity     → @Entity, ID reference (NOT @ManyToOne)
3. Repository     → Port + Adapter, JPQL
4. Domain Service → @Transactional, Entity→Domain 변환
5. DTO            → Request/Response, validation
6. Controller     → DTO 직접 반환, NOT ResponseEntity
7. Test           → 각 레이어별 테스트
```

## 레이어별 패턴

### 1. Domain Model (순수 Kotlin)

```kotlin
// modules/domains/{domain}/src/main/kotlin/.../domain/model/VerificationCode.kt
class VerificationCode private constructor(
    val id: VerificationCodeId,
    val userId: UserId,
    val code: String,
    val type: VerificationType,
    val expiresAt: Instant,
    private var _verifiedAt: Instant?,
) {
    val verifiedAt: Instant? get() = _verifiedAt

    companion object {
        fun create(userId: UserId, type: VerificationType): VerificationCode {
            val code = generateCode()
            return VerificationCode(
                id = VerificationCodeId.generate(),
                userId = userId,
                code = code,
                type = type,
                expiresAt = Instant.now().plus(5, ChronoUnit.MINUTES),
                _verifiedAt = null,
            )
        }

        fun reconstitute(...): VerificationCode = VerificationCode(...)

        private fun generateCode(): String = (100000..999999).random().toString()
    }

    fun verify(): Result<VerificationCode, VerificationError> {
        if (isExpired()) {
            return Result.failure(VerificationError.CodeExpired(expiresAt))
        }
        if (_verifiedAt != null) {
            return Result.failure(VerificationError.AlreadyVerified)
        }
        _verifiedAt = Instant.now()
        return Result.success(this)
    }

    fun isExpired(): Boolean = Instant.now().isAfter(expiresAt)
}
```

### 2. JPA Entity (NO @ManyToOne)

```kotlin
// adapter/out/persistence/VerificationCodeJpaEntity.kt
@Entity
@Table(name = "verification_codes")
class VerificationCodeJpaEntity(
    @Id
    val id: Long,

    @Column(name = "user_id", nullable = false)
    val userId: Long,  // FK as Long, NOT @ManyToOne

    @Column(nullable = false, length = 6)
    val code: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    val type: VerificationType,

    @Column(name = "expires_at", nullable = false)
    val expiresAt: Instant,

    @Column(name = "verified_at")
    var verifiedAt: Instant? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
)
```

### 3. Repository (Port + Adapter)

```kotlin
// port/out/VerificationCodeRepositoryPort.kt
interface VerificationCodeRepositoryPort {
    fun findByUserIdAndType(userId: UserId, type: VerificationType): VerificationCode?
    fun save(code: VerificationCode): VerificationCode
    fun deleteByUserId(userId: UserId)
}

// adapter/out/persistence/VerificationCodeRepositoryAdapter.kt
@Repository
class VerificationCodeRepositoryAdapter(
    private val jpaRepository: VerificationCodeJpaRepository,
    private val mapper: VerificationCodeMapper,
) : VerificationCodeRepositoryPort {

    override fun findByUserIdAndType(userId: UserId, type: VerificationType): VerificationCode? {
        return jpaRepository.findByUserIdAndType(userId.value, type)
            ?.let { mapper.toDomain(it) }
    }

    override fun save(code: VerificationCode): VerificationCode {
        val entity = mapper.toEntity(code)
        return mapper.toDomain(jpaRepository.save(entity))
    }
}
```

### 4. Application Service

```kotlin
// application/VerifyEmailService.kt
@Service
@Transactional
class VerifyEmailService(
    private val userRepository: UserRepositoryPort,
    private val verificationCodeRepository: VerificationCodeRepositoryPort,
    private val eventPublisher: EventPublisher,
) : VerifyEmailUseCase {

    override fun execute(command: VerifyEmailCommand): Result<User, VerificationError> {
        val user = userRepository.findById(command.userId)
            ?: return Result.failure(VerificationError.UserNotFound(command.userId))

        val verificationCode = verificationCodeRepository
            .findByUserIdAndType(command.userId, VerificationType.EMAIL_VERIFICATION)
            ?: return Result.failure(VerificationError.CodeNotFound)

        if (verificationCode.code != command.code) {
            return Result.failure(VerificationError.InvalidCode(command.code))
        }

        return verificationCode.verify()
            .flatMap { code ->
                verificationCodeRepository.save(code)
                user.verifyEmail()
            }
            .onSuccess { verifiedUser ->
                userRepository.save(verifiedUser)
                eventPublisher.publishAll(verifiedUser.domainEvents())
                verifiedUser.clearDomainEvents()
            }
    }
}
```

### 5. Controller (NOT ResponseEntity)

```kotlin
// adapter/in/web/VerificationController.kt
@RestController
@RequestMapping("/api/v1/users")
class VerificationController(
    private val verifyEmailUseCase: VerifyEmailUseCase,
) {
    @PostMapping("/{userId}/verify-email")
    fun verifyEmail(
        @PathVariable userId: Long,
        @RequestBody @Valid request: VerifyEmailRequest,
    ): UserResponse {  // NOT ResponseEntity<UserResponse>
        val command = VerifyEmailCommand(
            userId = UserId(userId),
            code = request.code,
        )

        return verifyEmailUseCase.execute(command)
            .fold(
                onSuccess = { UserResponse.from(it) },
                onFailure = { error ->
                    throw when (error) {
                        is VerificationError.UserNotFound ->
                            ResponseStatusException(NOT_FOUND, error.message)
                        is VerificationError.InvalidCode ->
                            ResponseStatusException(BAD_REQUEST, error.message)
                        is VerificationError.CodeExpired ->
                            ResponseStatusException(BAD_REQUEST, error.message)
                        else ->
                            ResponseStatusException(INTERNAL_SERVER_ERROR)
                    }
                }
            )
    }
}
```

## 흔한 실수

| 실수 | 올바른 방법 |
|------|------------|
| `ResponseEntity<T>` 반환 | DTO 직접 반환 |
| `@ManyToOne` 사용 | ID reference + 별도 쿼리 |
| Domain에 Spring 어노테이션 | 순수 Kotlin 유지 |
| `EnumType.ORDINAL` | `EnumType.STRING` 사용 |
| Entity 직접 반환 | Domain 변환 후 반환 |
| UUID 사용 | TSID 사용 (`TsidGenerator.generate()`) |
| throw Exception | Result 타입 반환 |

## ✅ 완료 조건

```bash
# 1. 컴파일 성공 (경고 0개)
./gradlew :modules:domains:{domain}:compileKotlin --warning-mode all
# → "BUILD SUCCESSFUL" 출력, warning 0개

# 2. 코드 포맷팅
./gradlew :modules:domains:{domain}:ktlintFormat
# → 자동 수정됨

# 3. 테스트 통과
./gradlew :modules:domains:{domain}:test
# → "BUILD SUCCESSFUL"

# 4. 전체 빌드 (최종 확인)
./gradlew build
# → "BUILD SUCCESSFUL"
```

**검증 One-liner:**
```bash
./gradlew :modules:domains:{domain}:ktlintFormat :modules:domains:{domain}:compileKotlin --warning-mode all :modules:domains:{domain}:test && echo "✅ READY FOR /validate"
```

## 📤 다음 단계로 전달

**`/validate`에 전달할 정보:**
- 생성/수정된 파일 목록
- 대상 도메인
- PR 범위

## TDD 워크플로우

```
1. RED:     실패하는 테스트 작성
2. GREEN:   최소한의 코드로 통과
3. REFACTOR: 코드 개선 (테스트 유지)
4. REPEAT:  다음 기능으로
```

자세한 TDD 가이드: [tdd-workflow/SKILL.md](../tdd-workflow/SKILL.md)

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| 컴파일 경고 발생 | 미사용 import/변수 | `--warning-mode all`로 확인 후 제거 |
| ktlint 실패 | 코드 스타일 위반 | `ktlintFormat` 실행 |
| ResponseEntity 사용 | Handler 반환 타입 오류 | DTO 직접 반환 |
| @ManyToOne 사용 | JPA 관계 금지 정책 | ID reference + 별도 쿼리 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/todolist` | 이전 단계: 작업 분해 |
| `/validate` | 다음 단계: 코드 검증 |
| `/techspec` | API 스펙 참조 |
| `/ddl` | DB 스키마 참조 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)

## 다음 단계

구현 완료 후 → `/validate`로 코드 품질 검증
