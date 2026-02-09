---
name: prd
description: "Documents product requirements with user stories and acceptance criteria. Use when defining what to build from user perspective. Triggers: PRD 작성, 요구사항 정의, user story, acceptance criteria, 기능 명세"
---

# PRD Skill (Product Requirements)

사용자 관점에서 **무엇을** 만들어야 하는지 정의합니다.

> 💡 **TechSpec과 다름**: PRD는 "무엇을", TechSpec은 "어떻게"

**Core principle:** User stories drive specs.

## 📌 작성자 / 독자

| 구분 | 내용 |
|------|------|
| **작성자** | 개발자 |
| **주요 독자** | 타직무 (프론트엔드, 디자인팀, QA팀, 기획자) |
| **목적** | "무엇을 만드나?" - 개발자가 타직무와 요구사항 공유 |

## Quick Start

```bash
# 1. 이전 문서 확인
cat docs/{domain}/{feature}/DESIGN_NOTES.md

# 2. User Story 작성
#    As a [user], I want [goal], So that [benefit]

# 3. Acceptance Criteria (Gherkin)
#    Given/When/Then 형식

# 4. PRD.md 작성
```

## 📥 이전 Skill에서 받을 정보

`/design`에서 전달받아야 할 정보:
- `docs/{domain}/{feature}/DESIGN_NOTES.md` 위치
- 선택된 솔루션 옵션 및 근거
- 핵심 제약사항 목록
- 대상 도메인

## 언제 사용하나요?

| 상황 | 이 skill? | 대안 |
|------|----------|------|
| 기능 요구사항 정의 | ✅ | - |
| 사용자 스토리 작성 | ✅ | - |
| 문제 자체가 불명확 | ❌ | `/planning` 먼저 |
| 설계 고민 필요 | ❌ | `/design` 먼저 |
| DB 스키마 설계 | ❌ | `/ddl` |
| API 스펙 정의 | ❌ | `/techspec` |

## User Story 템플릿

```markdown
### US-{N}: {Title}

**As a** {user type},
**I want** {goal/action},
**So that** {benefit/reason}.

**Acceptance Criteria**:
```gherkin
Scenario: {scenario name}
  Given {precondition}
  When {action}
  Then {expected result}
```

**Priority**: P0/P1/P2
**Complexity**: S/M/L
```

## PRD.md 템플릿

```markdown
# PRD: [기능명]

## Overview

[기능 개요 1-2문장]

## Scope

### In-Scope
- [x] 기능 1
- [x] 기능 2

### Out-of-Scope
- [ ] Future feature (v2)
- [ ] Related but separate concern

## User Stories

### US-1: [스토리 제목]

**As a** [사용자 유형],
**I want** [목표],
**So that** [이유].

**Acceptance Criteria**:
```gherkin
Scenario: [시나리오명]
  Given [전제조건]
  When [행동]
  Then [예상결과]
```

**Priority**: P0
**Complexity**: M

### US-2: [스토리 제목]
...

## Edge Cases

| Scenario | Expected Behavior |
|----------|-------------------|
| Empty input | Show validation error |
| Concurrent update | Last write wins |
| Network failure | Retry with exponential backoff |

## Success Metrics

- [ ] [측정 가능한 지표 1]
- [ ] [측정 가능한 지표 2]

## References

- [DESIGN_NOTES.md](./DESIGN_NOTES.md)
- [PLANNING.md](./PLANNING.md)
```

## ✅ 완료 조건

```bash
# 1. 필수 파일 존재 확인
test -f docs/{domain}/{feature}/PRD.md && echo "✅ PRD.md exists"

# 2. 필수 섹션 포함 확인
grep -q "User Story\|US-" docs/{domain}/{feature}/PRD.md && \
grep -q "Acceptance Criteria\|Given.*When.*Then" docs/{domain}/{feature}/PRD.md && \
grep -q "Scope\|In-Scope" docs/{domain}/{feature}/PRD.md && \
echo "✅ Required sections exist"

# 3. 최소 1개 User Story 확인
grep -c "US-" docs/{domain}/{feature}/PRD.md | \
  xargs -I {} sh -c '[ {} -ge 1 ] && echo "✅ At least 1 user story"'
```

**검증 One-liner:**
```bash
test -f docs/{domain}/{feature}/PRD.md && grep -q "US-" docs/{domain}/{feature}/PRD.md && grep -q "Scope" docs/{domain}/{feature}/PRD.md && echo "✅ READY FOR /ddl"
```

## 📋 Handoff Sign-off

다음 skill로 진행하기 전 체크:

- [ ] `PRD.md` 생성 완료
- [ ] 최소 1개 User Story (US-N) 포함
- [ ] 각 US에 Acceptance Criteria (Given/When/Then) 포함
- [ ] Scope 섹션 (In-Scope / Out-of-Scope) 작성
- [ ] Edge Cases 테이블 작성
- [ ] DESIGN_NOTES.md 참조 링크 확인
- [ ] **Review**: 타직무 (프론트엔드/QA) 이해 가능 여부

## 📤 다음 Skill로 전달

**`/ddl`에 전달할 정보:**
- `docs/{domain}/{feature}/PRD.md` 위치
- User Story에서 식별된 핵심 Entity 목록
- 데이터 저장/조회 요구사항
- 대상 도메인

## 💡 예시: 이메일 인증 PRD

```markdown
# PRD: 이메일 인증

## Overview

사용자가 회원가입 후 이메일을 통해 계정을 인증하는 기능

## Scope

### In-Scope
- [x] 인증 코드 이메일 발송
- [x] 인증 코드 검증
- [x] 인증 상태 업데이트

### Out-of-Scope
- [ ] 비밀번호 찾기 이메일 (v2)
- [ ] 이메일 변경 인증 (v2)

## User Stories

### US-1: 인증 코드 발송

**As a** 신규 가입자,
**I want** 이메일로 인증 코드를 받고 싶다,
**So that** 내 이메일이 유효함을 증명할 수 있다.

**Acceptance Criteria**:
```gherkin
Scenario: 인증 코드 발송 성공
  Given 회원가입 완료한 사용자
  When 인증 코드 발송 요청
  Then 6자리 인증 코드가 이메일로 발송됨
  And 인증 코드는 5분간 유효함
```

**Priority**: P0
**Complexity**: M

### US-2: 인증 코드 검증

**As a** 인증 코드를 받은 사용자,
**I want** 인증 코드를 입력하여 검증하고 싶다,
**So that** 계정이 활성화된다.

**Acceptance Criteria**:
```gherkin
Scenario: 인증 성공
  Given 유효한 인증 코드가 있는 사용자
  When 올바른 인증 코드 입력
  Then 계정 상태가 ACTIVE로 변경됨

Scenario: 만료된 코드
  Given 5분이 지난 인증 코드
  When 인증 코드 입력
  Then "인증 코드가 만료되었습니다" 에러 반환
```

**Priority**: P0
**Complexity**: S

## Edge Cases

| Scenario | Expected Behavior |
|----------|-------------------|
| 재발송 1분 이내 | 429 Too Many Requests |
| 잘못된 코드 5회 | 계정 임시 잠금 (30분) |
| 이미 인증된 계정 | 400 Already Verified |

## Success Metrics

- [ ] 가입 후 24시간 내 인증 완료율 > 95%
- [ ] 평균 인증 시간 < 3분
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| 검증 실패: "US-" 없음 | User Story 형식 불일치 | `### US-1:` 형식 준수 |
| 검증 실패: Scope 없음 | 섹션 누락 | `## Scope` + `### In-Scope` 추가 |
| Gherkin 형식 오류 | Given/When/Then 누락 | 각 키워드로 시작하는 줄 작성 |
| User Story가 너무 추상적 | "I want" 구체화 부족 | 측정 가능한 행동으로 재작성 |
| Edge Case 누락 | 시나리오 분석 부족 | 실패 케이스, 경계값 추가 |
| Acceptance Criteria 불명확 | 검증 불가능한 조건 | Then 절에 구체적 결과 명시 |
| 우선순위 혼란 | P0/P1/P2 기준 불명확 | MVP 필수=P0, 중요=P1, 권장=P2 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/design` | 이전 단계: 설계 고민 |
| `/ddl` | 다음 단계: DB 스키마 |
| `/techspec` | API 스펙 정의 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)

## 다음 단계

PRD 완료 후 → `/ddl`로 데이터 모델 설계
