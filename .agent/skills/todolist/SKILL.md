---
name: todolist
description: "Breaks down implementation into PR-sized tasks. Use when ready to start coding but need to plan work. Triggers: 작업 분해, TODO 정리, PR 계획, 구현 순서, 태스크 분리"
---

# TodoList Skill (작업 분해)

구현을 **PR 단위로 분해**하여 계획합니다.

> 💡 **핵심**: 작고 독립적인 PR로 분해 → 리뷰 용이 → 빠른 머지

**Core principle:** Small PRs, fast merges.

## 📌 작성자 / 독자

| 구분 | 내용 |
|------|------|
| **작성자** | 개발자 |
| **주요 독자** | 개발자 본인, 리뷰어 |
| **목적** | "어떤 순서로?" - PR 단위 작업 분해 및 의존성 정리 |

## Quick Start

```bash
# 1. Tech Spec 확인
cat docs/{domain}/{feature}/TECH_SPEC.md

# 2. 헥사고날 레이어 순서로 분해
#    Domain → Repository → Service → Controller

# 3. TODOLIST.md 작성
# 4. TodoWrite로 추적 시작
```

## 📥 이전 Skill에서 받을 정보

`/techspec`에서 전달받아야 할 정보:
- `docs/{domain}/{feature}/TECH_SPEC.md` 위치
- API 엔드포인트 목록
- Port 인터페이스 정의
- 대상 도메인

## 언제 사용하나요?

| 상황 | 이 skill? | 대안 |
|------|----------|------|
| 구현 전 작업 계획 | ✅ | - |
| PR 크기 분해 | ✅ | - |
| 기술 스펙 미정 | ❌ | `/techspec` 먼저 |
| 바로 코딩 시작 | ❌ | `/implement` |

## PR 분해 원칙

### 1. 레이어별 분리
```
PR #1: Domain Model (Entity, Value Object, Domain Event)
PR #2: Repository (Port + Adapter)
PR #3: Application Service
PR #4: API Controller + DTO
PR #5: Integration Test
```

### 2. 기능별 수직 분리
```
PR #1: 인증 코드 발송 (전체 레이어)
PR #2: 인증 코드 검증 (전체 레이어)
```

### 3. PR 크기 가이드
```
Small:  ~200 lines   (선호)
Medium: ~400 lines   (허용)
Large:  ~600 lines   (분해 권장)
XL:     800+ lines   (필수 분해)
```

## TODOLIST.md 템플릿

```markdown
# TodoList: [기능명]

## 관련 문서
- [TECH_SPEC.md](./TECH_SPEC.md)
- [DDL.md](./DDL.md)
- [PRD.md](./PRD.md)

## PR 계획

### PR #1: Domain Model [S]

**Focus**: VerificationCode 도메인 모델

**Files**:
- [ ] `domain/model/VerificationCode.kt`
- [ ] `domain/model/VerificationCodeId.kt`
- [ ] `domain/vo/VerificationType.kt`
- [ ] `domain/event/EmailVerifiedEvent.kt`
- [ ] `domain/error/VerificationError.kt`

**Acceptance**:
- [ ] 컴파일 성공
- [ ] 단위 테스트 통과

---

### PR #2: Repository Layer [S]

**Focus**: 영속화 레이어

**Depends**: PR #1

**Files**:
- [ ] `port/out/VerificationCodeRepositoryPort.kt`
- [ ] `adapter/out/VerificationCodeJpaEntity.kt`
- [ ] `adapter/out/VerificationCodeJpaRepository.kt`
- [ ] `adapter/out/VerificationCodeRepositoryAdapter.kt`
- [ ] `adapter/out/VerificationCodeMapper.kt`

**Acceptance**:
- [ ] 컴파일 성공
- [ ] Repository 테스트 통과

---

### PR #3: Application Service [M]

**Focus**: 비즈니스 로직 조율

**Depends**: PR #2

**Files**:
- [ ] `port/in/SendVerificationCodeUseCase.kt`
- [ ] `port/in/VerifyEmailUseCase.kt`
- [ ] `application/SendVerificationCodeService.kt`
- [ ] `application/VerifyEmailService.kt`

**Acceptance**:
- [ ] 컴파일 성공
- [ ] 서비스 테스트 통과
- [ ] 이벤트 발행 확인

---

### PR #4: API Controller [M]

**Focus**: REST API 엔드포인트

**Depends**: PR #3

**Files**:
- [ ] `adapter/in/web/VerificationController.kt`
- [ ] `adapter/in/web/dto/SendVerificationRequest.kt`
- [ ] `adapter/in/web/dto/VerifyEmailRequest.kt`
- [ ] `adapter/in/web/dto/VerificationResponse.kt`

**Acceptance**:
- [ ] 컴파일 성공
- [ ] API 테스트 통과 (MockMvc)

---

### PR #5: Integration Test [S]

**Focus**: E2E 통합 테스트

**Depends**: PR #4

**Files**:
- [ ] `test/.../VerificationIntegrationTest.kt`

**Acceptance**:
- [ ] 전체 플로우 테스트 통과
- [ ] 에러 케이스 테스트 통과

## 진행 상황

| PR | Status | Note |
|----|--------|------|
| #1 | ⬜ Pending | |
| #2 | ⬜ Pending | |
| #3 | ⬜ Pending | |
| #4 | ⬜ Pending | |
| #5 | ⬜ Pending | |

**Legend**: ⬜ Pending | 🟡 In Progress | ✅ Merged | 🔴 Blocked
```

## 크기 추정 가이드

| Size | Lines | Typical Content |
|------|-------|-----------------|
| S | ~200 | 단일 Entity + 테스트 |
| M | ~400 | Entity + Repository + Service |
| L | ~600 | 전체 수직 슬라이스 |
| XL | 800+ | **분해 필요** |

## ✅ 완료 조건

```bash
# 1. TODOLIST.md 존재 확인
test -f docs/{domain}/{feature}/TODOLIST.md && echo "✅ TODOLIST.md exists"

# 2. PR 계획 포함 확인
grep -q "PR #" docs/{domain}/{feature}/TODOLIST.md && \
echo "✅ PR plan exists"

# 3. 파일 목록 포함 확인
grep -q "\.kt" docs/{domain}/{feature}/TODOLIST.md && \
echo "✅ File list exists"

# 4. Acceptance 기준 포함 확인
grep -q "Acceptance\|acceptance" docs/{domain}/{feature}/TODOLIST.md && \
echo "✅ Acceptance criteria exists"
```

**검증 One-liner:**
```bash
test -f docs/{domain}/{feature}/TODOLIST.md && grep -q "PR #1" docs/{domain}/{feature}/TODOLIST.md && echo "✅ READY FOR /implement"
```

## 📤 다음 Skill로 전달

**`/implement`에 전달할 정보:**
- `docs/{domain}/{feature}/TODOLIST.md` 위치
- 현재 PR 번호 및 Focus 영역
- 의존성 (이전 PR 완료 여부)

## 💡 예시: 이메일 인증 TodoList

```markdown
# TodoList: 이메일 인증

## PR 계획

### PR #1: Domain Model [S]

**Focus**: VerificationCode 도메인

**Files**:
- [ ] `modules/domains/user/src/main/kotlin/.../domain/model/VerificationCode.kt`
- [ ] `modules/domains/user/src/main/kotlin/.../domain/model/VerificationCodeId.kt`
- [ ] `modules/domains/user/src/main/kotlin/.../domain/vo/VerificationType.kt`
- [ ] `modules/domains/user/src/main/kotlin/.../domain/event/EmailVerifiedEvent.kt`

**Acceptance**:
- [ ] `./gradlew :modules:domains:user:compileKotlin`

---

### PR #2: Repository [S]

**Depends**: PR #1

**Files**:
- [ ] `port/out/VerificationCodeRepositoryPort.kt`
- [ ] `adapter/out/persistence/VerificationCodeJpaEntity.kt`
- [ ] `adapter/out/persistence/VerificationCodeJpaRepository.kt`
- [ ] `adapter/out/persistence/VerificationCodeRepositoryAdapter.kt`

**Acceptance**:
- [ ] Repository 테스트 통과

---

### PR #3: Service + Controller [M]

**Depends**: PR #2

**Files**:
- [ ] `port/in/VerifyEmailUseCase.kt`
- [ ] `application/VerifyEmailService.kt`
- [ ] `adapter/in/web/VerificationController.kt`

**Acceptance**:
- [ ] API 테스트 통과
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| PR이 너무 큼 | 분해 부족 | 레이어별로 더 분리, S/M 크기 유지 |
| 의존성 순환 | 분해 순서 오류 | Domain → Repository → Service → Controller 순서 유지 |
| 파일 누락 | 체크리스트 부족 | 헥사고날 레이어별 확인, TECH_SPEC 참조 |
| Acceptance 기준 불명확 | 검증 방법 미정의 | Gradle 명령어, 테스트 결과 명시 |
| 테스트 PR 누락 | 테스트 분리 안 함 | Integration Test PR 별도 추가 |
| 크기 추정 오류 | 과소/과대 추정 | 레퍼런스 구현 라인 수 참조 |
| 진행 상황 추적 실패 | Status 업데이트 누락 | TodoWrite 연동, Legend 사용 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/techspec` | 이전 단계: 기술 스펙 |
| `/implement` | 다음 단계: 코드 구현 |
| `/validate` | 코드 검증 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)

## 다음 단계

TODOLIST 완료 후 → `/implement`로 PR #1부터 구현 시작
