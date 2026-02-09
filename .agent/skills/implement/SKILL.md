---
name: implement
description: "Use when ready to write actual code after planning phase. Implements code following TodoList and Hexagonal Architecture patterns. Triggers: 구현 시작, 코드 작성, implement, PR 구현, coding, 개발 시작"
---

# Implement Skill (코드 구현)

TodoList 기반으로 Hexagonal Architecture 패턴에 따라 코드를 구현.

> 🚨 **TDD 필수**: 🔴 RED → 🟢 GREEN → 🔵 REFACTOR → 반복
> 자세한 가이드: [tdd-workflow](../tdd-workflow/SKILL.md)

**Core principle:** Test first, code second.

## Quick Start

```bash
/implement email-verification --domain user --pr 1
```

## Output Example

```
━━━ /implement email-verification --domain user --pr 1 ━━━━━━━━━

📋 PR #1: Domain Model 구현 시작

🔴 RED: 테스트 작성
   → VerificationCodeTest.kt 생성
   → 3개 테스트 케이스 작성
   → ./gradlew test → ❌ FAILED (expected)

🟢 GREEN: 최소 구현
   → VerificationCode.kt 구현
   → VerificationCodeId.kt, VerificationType.kt 생성
   → ./gradlew test → ✅ PASSED

🔵 REFACTOR: 코드 개선
   → 팩토리 메서드 분리 (create/reconstitute)
   → ./gradlew test → ✅ PASSED

📋 생성된 파일:
   - domain/model/VerificationCode.kt
   - domain/model/VerificationCodeId.kt
   - domain/vo/VerificationType.kt
   - domain/error/VerificationError.kt

✅ PR #1 완료! → /validate로 검증 진행
```

## 📥 입력

`/todolist`에서 전달받을 정보:
- `docs/{domain}/{feature}/TODOLIST.md` 위치
- 현재 PR 번호 및 Focus 영역
- 의존성 (이전 PR 완료 여부)

## 언제 사용하나요?

| 상황 | 이 skill? | 대안 |
|------|----------|------|
| TodoList 완료, 코드 작성 | ✅ | - |
| 설계/분석 필요 | ❌ | `/design` |
| API 스펙 미정 | ❌ | `/techspec` |
| 작업 분해 필요 | ❌ | `/todolist` |

## 구현 순서 (TDD + Hexagonal)

| # | Layer | TDD | 구현 내용 | 테스트 유형 |
|---|-------|-----|----------|-------------|
| 1 | Domain Model | ✅ | 순수 Kotlin, 비즈니스 로직 | 단위 테스트 |
| 2 | JPA Entity | ❌ | @Entity, ID reference (NOT @ManyToOne) | - |
| 3 | Repository | ✅ | Port + Adapter, JPQL | 통합 테스트 |
| 4 | Application Service | ✅ | @Transactional, Entity→Domain 변환 | 단위 (Mock) |
| 5 | DTO | ❌ | Request/Response, validation | - |
| 6 | Controller | ✅ | DTO 직접 반환 (NOT ResponseEntity) | MockMvc |

## 핵심 패턴

### Domain Model (순수 Kotlin)

```kotlin
class VerificationCode private constructor(
    val id: VerificationCodeId,
    val userId: UserId,
    val code: String,
    private var _verifiedAt: Instant?,
) {
    companion object {
        fun create(userId: UserId, type: VerificationType): VerificationCode { ... }
        fun reconstitute(...): VerificationCode { ... }  // DB 복원용
    }

    fun verify(): Result<VerificationCode, VerificationError> {
        if (isExpired()) return Result.failure(VerificationError.CodeExpired(expiresAt))
        _verifiedAt = Instant.now()
        return Result.success(this)
    }
}
```

### JPA Entity (NO @ManyToOne)

```kotlin
@Entity
@Table(name = "verification_codes")
class VerificationCodeJpaEntity(
    @Id val id: Long,
    @Column(name = "user_id") val userId: Long,  // FK as Long, NOT @ManyToOne
    @Enumerated(EnumType.STRING) val type: VerificationType,
)
```

### Repository (Port + Adapter)

```kotlin
// Port
interface VerificationCodeRepositoryPort {
    fun findByUserIdAndType(userId: UserId, type: VerificationType): VerificationCode?
    fun save(code: VerificationCode): VerificationCode
}

// Adapter
@Repository
class VerificationCodeRepositoryAdapter(
    private val jpaRepository: VerificationCodeJpaRepository,
    private val mapper: VerificationCodeMapper,
) : VerificationCodeRepositoryPort { ... }
```

### Controller (NOT ResponseEntity)

```kotlin
@RestController
@RequestMapping("/api/v1/users")
class VerificationController(private val verifyEmailUseCase: VerifyEmailUseCase) {
    @PostMapping("/{userId}/verify-email")
    fun verifyEmail(@PathVariable userId: Long, @RequestBody @Valid request: VerifyEmailRequest): UserResponse {
        return verifyEmailUseCase.execute(command).fold(
            onSuccess = { UserResponse.from(it) },
            onFailure = { throw it.toResponseException() }
        )
    }
}
```

> 📖 **상세 패턴**: [references/PATTERNS.md](./references/PATTERNS.md)

## 흔한 실수

| ❌ 실수 | ✅ 올바른 방법 |
|--------|--------------|
| `ResponseEntity<T>` 반환 | DTO 직접 반환 |
| `@ManyToOne` 사용 | ID reference + 별도 쿼리 |
| Domain에 Spring 어노테이션 | 순수 Kotlin 유지 |
| `EnumType.ORDINAL` | `EnumType.STRING` |
| UUID 사용 | `TsidGenerator.generate()` |
| throw Exception | Result 타입 반환 |

## ✅ 완료 조건

```bash
./gradlew :modules:domains:{domain}:ktlintFormat compileKotlin test && echo "✅ READY FOR /validate"
```

## 📤 출력

`/validate`에 전달할 정보:
- 생성/수정된 파일 목록
- 대상 도메인
- PR 범위

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| 컴파일 경고 | 미사용 import/변수 | `--warning-mode all`로 확인 |
| ktlint 실패 | 스타일 위반 | `ktlintFormat` 실행 |
| ResponseEntity 사용 | 반환 타입 오류 | DTO 직접 반환 |
| @ManyToOne 사용 | JPA 관계 금지 | ID reference 사용 |
| Domain에 Spring | 레이어 순수성 위반 | Adapter로 이동 |
| UUID 사용 | ID 규칙 위반 | TSID 사용 |
| throw Exception | 에러 패턴 위반 | Result 반환 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/todolist` | 이전: 작업 분해 |
| `/validate` | 다음: 코드 검증 |
| `tdd-workflow` | ⚠️ **필수**: TDD 가이드 |
| `/techspec` | API 스펙 참조 |
| `/ddl` | DB 스키마 참조 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)
