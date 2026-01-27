---
name: design
description: "Architectural exploration and design decisions. Use when requirements are clear but solution is not. Triggers: 설계해줘, 어떻게 만들지, 아키텍처 고민, 구조 설계"
---

# Design Skill (설계 고민)

**어떻게** 만들지 설계 옵션을 탐색합니다.

> 💡 **핵심**: 여러 방안을 비교하고 근거 있는 선택

**Core principle:** Options before decisions.

## 📌 작성자 / 독자

| 구분 | 내용 |
|------|------|
| **작성자** | 개발자 (설계자) |
| **주요 독자** | 개발팀, 아키텍트 |
| **목적** | "어떻게 만드나?" - 설계 결정 및 근거 문서화 |

## Quick Start

```bash
# 1. PLANNING.md 확인 (있다면)
cat docs/{domain}/{feature}/PLANNING.md

# 2. 기존 패턴 파악
ls modules/domains/user/  # 참조 구현

# 3. 설계 옵션 탐색 및 비교
# 4. DESIGN_NOTES.md 작성
```

## 📥 이전 Skill에서 받을 정보

`/planning`에서 전달받아야 할 정보 (선택적):
- `docs/{domain}/{feature}/PLANNING.md` 위치
- 핵심 요구사항 목록
- 범위 (In-Scope / Out-of-Scope)
- 대상 도메인

## 언제 사용하나요?

| 상황 | 이 skill? | 대안 |
|------|----------|------|
| 구현 방법 고민 | ✅ | - |
| 여러 방안 비교 필요 | ✅ | - |
| 아키텍처 결정 | ✅ | - |
| 요구사항 자체가 불명확 | ❌ | `/planning` 먼저 |
| 설계 완료, 스펙 작성 | ❌ | `/prd` |

## 헥사고날 아키텍처 체크리스트

### Domain Layer (순수 Kotlin)
```kotlin
// ✅ CORRECT: Spring-free domain with AbstractAggregateRoot
class User private constructor(
    override val id: UserId,
    private var _email: Email,
    private var _status: UserStatus,
) : AbstractAggregateRoot<UserId>() {
    val email: Email get() = _email
    val status: UserStatus get() = _status

    companion object {
        fun create(email: Email): User { ... }      // 새 엔티티 (이벤트 O)
        fun reconstitute(...): User { ... }         // DB 복원 (이벤트 X)
    }

    fun activate(): Result<User, UserError> { ... }
}

// ❌ WRONG: Spring in domain
@Entity  // FORBIDDEN
class User { ... }

// ❌ WRONG: data class for domain entity
data class User(...)  // Use class with private constructor
```

### Port 설계
```kotlin
// Input Port (UseCase)
interface ActivateUserUseCase : UseCase<ActivateUserCommand, Result<User, UserError>>

// Output Port (Repository)
interface UserRepositoryPort : Repository<User, UserId> {
    fun findByEmail(email: Email): User?
}
```

### Adapter 설계
```kotlin
// JPA Adapter
class UserRepositoryAdapter(
    private val jpaRepository: UserJpaRepository,
    private val mapper: UserMapper,
) : UserRepositoryPort {
    override fun save(user: User): User {
        val entity = mapper.toEntity(user)
        return mapper.toDomain(jpaRepository.save(entity))
    }
}
```

## DESIGN_NOTES.md 템플릿

```markdown
# [기능명] 설계 노트

## 1. 컨텍스트
- **요구사항 참조**: [PLANNING.md](./PLANNING.md)
- **핵심 문제**: [해결해야 할 기술적 문제]

## 2. 설계 옵션

### Option A: [방안명]
**설명**: ...

**장점**:
- ...

**단점**:
- ...

**코드 예시**:
```kotlin
// 예시 코드
```

### Option B: [방안명]
...

## 3. 결정

| 항목 | 선택 | 근거 |
|------|------|------|
| 인증 방식 | Option A | 단순성, 기존 패턴 일관성 |

## 4. 헥사고날 매핑

| Layer | Component | 책임 |
|-------|-----------|------|
| Domain | `User.activate()` | 상태 전이 로직 |
| Application | `ActivateUserService` | 조율, 트랜잭션 |
| Adapter | `UserRepositoryAdapter` | JPA 영속화 |

## 5. 다음 단계
→ `/prd`로 요구사항 상세화
```

## 설계 체크포인트

### 도메인 순수성
- [ ] 도메인 모델에 Spring 어노테이션 없음
- [ ] 도메인에 JPA 의존성 없음
- [ ] 비즈니스 로직이 도메인에 위치

### 의존성 방향
- [ ] Domain → (nothing)
- [ ] Application → Domain
- [ ] Adapter → Application, Domain

### ID 전략
- [ ] TSID 사용 (`TsidGenerator.generate()`)
- [ ] Value Class로 래핑 (`UserId(value: Long)`)

### 에러 처리
- [ ] Result 타입 사용 (예외 대신)
- [ ] Sealed interface로 에러 정의

## ✅ 완료 조건

```bash
# 1. 필수 파일 존재 확인
test -f docs/{domain}/{feature}/DESIGN_NOTES.md && echo "✅ DESIGN_NOTES.md exists"

# 2. 필수 섹션 포함 확인
grep -q "설계 옵션\|Option" docs/{domain}/{feature}/DESIGN_NOTES.md && \
grep -q "결정\|Decision" docs/{domain}/{feature}/DESIGN_NOTES.md && \
echo "✅ Required sections exist"
```

**검증 One-liner:**
```bash
test -f docs/{domain}/{feature}/DESIGN_NOTES.md && grep -q "Option" docs/{domain}/{feature}/DESIGN_NOTES.md && echo "✅ READY FOR /prd"
```

## 📋 Handoff Sign-off

다음 skill로 진행하기 전 체크:

- [ ] `DESIGN_NOTES.md` 생성 완료
- [ ] 최소 2개 설계 옵션 비교 (장단점 포함)
- [ ] 결정 테이블 (선택 + 근거) 작성
- [ ] 헥사고날 매핑 테이블 작성
- [ ] 도메인 순수성 체크포인트 확인
- [ ] 참조 구현 (modules/domains/user/) 패턴 준수
- [ ] **Review**: 아키텍트/시니어 설계 검토

## 📤 다음 Skill로 전달

**`/prd`에 전달할 정보:**
- `docs/{domain}/{feature}/DESIGN_NOTES.md` 위치
- 선택된 설계 옵션 및 근거
- 헥사고날 레이어 매핑
- 대상 도메인

## 💡 예시: 이메일 인증 설계

```markdown
# 이메일 인증 설계 노트

## 1. 컨텍스트
- **요구사항 참조**: [PLANNING.md](./PLANNING.md)
- **핵심 문제**: 인증 코드 생성/검증을 어디서 처리할 것인가?

## 2. 설계 옵션

### Option A: 별도 VerificationCode 애그리게이트
**설명**: User와 독립적인 VerificationCode 도메인 모델

**장점**:
- 단일 책임 원칙 준수
- 인증 로직 재사용 가능

**단점**:
- 복잡성 증가
- User와 동기화 필요

### Option B: User 내부 상태로 관리
**설명**: User.pendingVerification 필드로 처리

**장점**:
- 단순한 구조
- 트랜잭션 경계 명확

**단점**:
- User 애그리게이트 비대화

## 3. 결정

| 항목 | 선택 | 근거 |
|------|------|------|
| 인증 구조 | Option A | 향후 다른 인증 유형 확장 고려 |

## 4. 헥사고날 매핑

| Layer | Component | 책임 |
|-------|-----------|------|
| Domain | `VerificationCode` | 코드 생성, 만료 검증 |
| Domain | `User.verify()` | 상태 전이 |
| Application | `VerifyEmailService` | 조율 |
| Adapter | `VerificationCodeRepositoryAdapter` | 영속화 |

## 5. 다음 단계
→ `/prd`로 요구사항 상세화
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| 옵션이 너무 많음 | 범위 불명확 | 핵심 제약조건 먼저 정의, 요구사항 재확인 |
| 기존 패턴과 충돌 | 아키텍처 이해 부족 | modules/domains/user/ 참조 구현 확인 |
| 결정 어려움 | 정보 부족 | PoC 구현 후 결정, 팀 논의 |
| 도메인 경계 불명확 | 애그리게이트 설계 미흡 | 트랜잭션 경계 기준으로 재분석 |
| 복잡한 의존성 | 순환 참조 | Port/Adapter 패턴으로 분리 |
| 확장성 고려 부족 | 단기 관점 설계 | OCP 원칙 적용, 인터페이스 추출 |
| 헥사고날 매핑 오류 | 레이어 책임 혼동 | 참조 문서 확인, 각 레이어 책임 명확화 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/planning` | 이전 단계: 요구사항 발견 |
| `/prd` | 다음 단계: 요구사항 상세 |
| `/techspec` | 기술 스펙 정의 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)

## 다음 단계

DESIGN 완료 후 → `/prd`로 요구사항 상세화
