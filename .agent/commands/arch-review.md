# /arch-review Command

헥사고날 아키텍처 준수 여부를 검토하는 커맨드.

## Usage

```
/arch-review
/arch-review --module user
/arch-review --focus dependencies
/arch-review --full
```

## Review Areas

### 1. 의존성 방향 검증

```
✅ Domain → (nothing)
✅ Application → Domain only
✅ Adapter → Application, Domain
✅ Infrastructure → Application, Domain

❌ Domain → Spring
❌ Domain → JPA
❌ Application → Adapter (direct)
```

### 2. 도메인 순수성 검증

```kotlin
// ❌ 위반 사항 탐지
@Entity  // 도메인에서 금지
@Service // 도메인에서 금지
@Component // 도메인에서 금지
import org.springframework.* // 도메인에서 금지
import jakarta.persistence.* // 도메인에서 금지
```

### 3. 포트/어댑터 패턴 검증

```
✅ UseCase 인터페이스 존재
✅ Repository 인터페이스 존재
✅ Adapter가 Port 구현
✅ Controller가 UseCase 주입
```

### 4. 코드 표준 검증

```
✅ TSID 사용 (UUID 아님)
✅ Result 타입 사용 (throw 아님)
✅ Value Object 사용
✅ sealed class/interface 에러 타입
```

## Checks

| Check | Rule | Severity |
|-------|------|----------|
| Domain Purity | No Spring/JPA in domain | Critical |
| Dependency Direction | Correct layer dependencies | Critical |
| Port Pattern | UseCase/Repository interfaces | High |
| ID Generation | TSID usage | High |
| Error Handling | Result type usage | High |
| Value Objects | Proper VO usage | Medium |

## Arguments

| Argument | Description | Example |
|----------|-------------|---------|
| `--module` | 특정 모듈만 검토 | `user`, `core` |
| `--focus` | 특정 영역 집중 | `dependencies`, `purity`, `patterns` |
| `--full` | 전체 상세 검토 | |
| `--fix` | 자동 수정 제안 | |

## Output Format

```markdown
# Architecture Review Report

## Summary
- ✅ Passed: 15
- ⚠️ Warnings: 3
- ❌ Violations: 1

## Critical Violations
1. ❌ `modules/domains/user/domain/model/User.kt:5`
   - Issue: Spring @Entity annotation in domain
   - Fix: Move to adapter/output/persistence/UserJpaEntity.kt

## Warnings
1. ⚠️ `modules/domains/user/application/service/CreateUserService.kt:23`
   - Issue: Throwing exception instead of returning Result
   - Suggestion: Return Result.failure(error)

2. ⚠️ `modules/domains/user/domain/vo/UserId.kt:8`
   - Issue: Using UUID instead of TSID
   - Suggestion: Use TsidGenerator.generate()

## Passed Checks
- ✅ Port interfaces properly defined
- ✅ Adapter implements Port
- ✅ Controller depends on UseCase
- ✅ Domain events properly structured
...

## Recommendations
1. Consider extracting common validation logic
2. Add missing tests for edge cases
```

## ArchUnit Integration

```bash
# ArchUnit 테스트 실행
./gradlew :apps:service:test --tests "*ArchitectureTest*"
```

```kotlin
// 자동 검증되는 규칙들
@ArchTest
val `domain should not depend on infrastructure` = noClasses()
    .that().resideInAPackage("..domain..")
    .should().dependOnClassesThat()
    .resideInAnyPackage("..adapter..", "..infrastructure..")

@ArchTest
val `domain should not use spring annotations` = noClasses()
    .that().resideInAPackage("..domain..")
    .should().beAnnotatedWith("org.springframework..")
```

## Example Session

```
User: /arch-review --module user

Claude:
🔍 Architecture Review: modules/domains/user

## Scanning Files...
- domain/model/*.kt
- domain/vo/*.kt
- domain/event/*.kt
- application/port/**/*.kt
- application/service/*.kt
- adapter/output/**/*.kt

## Results

### ✅ Domain Purity
No Spring/JPA dependencies found in domain layer

### ✅ Dependency Direction
All dependencies flow correctly (inward)

### ⚠️ Code Patterns
- Line 45 in CreateUserService.kt: Consider using Result.flatMap

### ✅ Port/Adapter Pattern
- CreateUserUseCase → CreateUserService ✓
- UserRepositoryPort → UserRepositoryAdapter ✓

### Summary
Score: 95/100
Recommendations: 1 minor improvement suggested
```

## Related

- `/tdd` - TDD 워크플로우
- `/code-review` - 코드 리뷰
- `/test` - 테스트 실행
