# Skill Format Guide

Anthropic Skills + obra/superpowers 분석 기반 표준 포맷 가이드.

---

## 1. YAML Frontmatter (필수)

```yaml
---
name: skill-name-hyphenated
description: "Use when [triggering condition]. [What it does]. Triggers: /skill-name, 한글키워드"
---
```

### 규칙

| 필드 | 규칙 | 예시 |
|------|------|------|
| **name** | 소문자, 하이픈만, 최대 64자 | `test-driven-development` |
| **description** | "Use when..." 시작, 트리거 포함, 최대 500자 | 아래 참조 |

### Description 작성법

**DO:**
- "Use when..." 으로 시작 (트리거 조건 명시)
- 구체적 증상, 상황, 키워드 포함
- 제3자 시점으로 작성
- `Triggers:` 로 호출 키워드 명시

**DON'T:**
- 워크플로우 요약 금지 (Claude가 description만 보고 스킵할 수 있음)
- "I can help..." 1인칭 금지
- 모호한 표현 금지 ("Helpful utility")

```yaml
# ❌ BAD - 워크플로우 요약 포함
description: "PRD 작성 - planning.md를 읽고 user story를 정의하고 기능 명세를 작성"

# ✅ GOOD - 트리거 조건만
description: "Use when defining feature requirements after planning phase. Triggers: /prd, PRD 작성, 요구사항 정의"
```

---

## 2. 섹션 구조

### 2.1 필수 섹션 (순서 준수)

```markdown
# Skill Name

## Overview
[1-2문장 핵심 설명]
**Core principle:** [핵심 원칙]

## When to Use
[사용 시점, 전제조건]

## [Core Content]
[핵심 워크플로우 또는 패턴]

## Troubleshooting (실행형 skill)
| 문제 | 원인 | 해결 |
|------|------|------|

## Related Skills
| Skill | 관계 |
|-------|------|
```

### 2.2 유형별 추가 섹션

| Skill 유형 | 추가 필수 섹션 |
|------------|---------------|
| **실행형** (implement, validate) | Output Example, Troubleshooting |
| **문서생성형** (prd, ddl, techspec) | 💡 Output Template, Handoff Checklist |
| **규칙강제형** (TDD, verification) | The Iron Law, Red Flags, Rationalization Table |
| **Orchestrator** (feature, workflow) | Workflow Map (시각화), Entry Points |

---

## 3. The Iron Law 패턴 (규칙강제형)

규칙 준수가 핵심인 skill에 적용:

```markdown
## The Iron Law

\`\`\`
NO [ACTION] WITHOUT [PREREQUISITE] FIRST
\`\`\`

[규칙 위반 시 처리 방법]

**No exceptions:**
- [예외 불가 케이스 1]
- [예외 불가 케이스 2]
```

**예시:**
```markdown
## The Iron Law

\`\`\`
NO FIXES WITHOUT ROOT CAUSE INVESTIGATION FIRST
\`\`\`

If you haven't completed Phase 1, you cannot propose fixes.
```

---

## 4. 코드 예시 패턴

### 4.1 Good/Bad 비교

```markdown
<Bad>
\`\`\`kotlin
// ❌ ResponseEntity 반환
fun getUser(): ResponseEntity<UserResponse>
\`\`\`
</Bad>

<Good>
\`\`\`kotlin
// ✅ DTO 직접 반환
fun getUser(): UserResponse
\`\`\`
</Good>
```

### 4.2 Shalux-Mini 특화 패턴

항상 포함할 패턴:
- `sealed class Result` vs Exception
- DTO 직접 반환 vs ResponseEntity
- `deletedAt IS NULL` 조건 필수
- ID 참조 vs JPA 관계 매핑

---

## 5. Troubleshooting 표준

```markdown
## Troubleshooting

| 문제 | 원인 | 해결 |
|------|------|------|
| [증상] | [근본 원인] | [해결 방법] |
```

**Shalux-Mini 공통:**

| 문제 | 원인 | 해결 |
|------|------|------|
| SpringDoc 스키마 깨짐 | `ResponseEntity` 반환 | DTO 직접 반환 |
| 삭제된 데이터 조회됨 | `deletedAt IS NULL` 누락 | 쿼리 조건 추가 |
| N+1 쿼리 발생 | `@OneToMany` 사용 | ID 참조 + 별도 쿼리 |
| 컴파일 경고 | 미사용 import, 타입 불일치 | `--warning-mode all` 확인 |

---

## 6. Red Flags 패턴 (규칙강제형)

```markdown
## Red Flags - STOP

- [위반 신호 1]
- [위반 신호 2]
- **ANY [위반 패턴 설명]**

**All of these mean: [취해야 할 행동]**
```

---

## 7. Rationalization Table (규칙강제형)

```markdown
## Rationalization Prevention

| Excuse | Reality |
|--------|---------|
| "[변명]" | [사실] |
| "[변명]" | [사실] |
```

---

## 8. Handoff Checklist (문서생성형)

```markdown
## 📤 Handoff to `/next-skill`

**전달 정보:**
- [항목 1]
- [항목 2]

### 📋 Sign-off Checklist

**[카테고리] 확인:**
- [ ] [확인 항목]
- [ ] [확인 항목]

> **💬 Sign-off**: "위 체크리스트 확인 완료, `/next-skill` 진행해주세요"
```

---

## 9. Related Skills 표준

```markdown
## Related Skills

| Skill | 관계 |
|-------|------|
| `/prev-skill` | 선행: [설명] |
| `/next-skill` | 후행: [설명] |
| `/feature` | 전체 워크플로우 오케스트레이터 |
```

---

## 10. 다이어그램 작성 규칙

### ASCII 아트 금지

ASCII 다이어그램은 폰트/터미널에 따라 깨지므로 **마크다운 테이블/리스트**로 대체.

```markdown
# ❌ BAD - ASCII 다이어그램
┌─────────────┐     ┌─────────────┐
│  Phase 1    │────▶│  Phase 2    │
└─────────────┘     └─────────────┘

# ✅ GOOD - 마크다운 테이블
| Phase | 이름 | Skill | 산출물 |
|-------|------|-------|--------|
| **1** | DISCOVERY | `/kickoff` | PLANNING.md |
| **2** | SPEC | `/prd` | PRD.md |
```

### Workflow 표현 방법

**테이블 형식 (권장):**
```markdown
| Phase | 목표 | 핵심 질문 | 산출물 |
|-------|------|----------|--------|
| **1. INTENTION** | 의도 파악 | 왜 필요한가? | 문제 정의 |
| **2. AARRR** | 비즈니스 목표 | KPI는? | 성공 지표 |
```

**분기 표현:**
```markdown
**Phase 3 분기:**
- 복잡한 결정 필요 → `/design`
- 바로 진행 가능 → `/prd`
```

**순서 표현:**
```markdown
**Phase 흐름:**
1. DISCOVERY → DESIGN (선택) → SPEC
2. SPEC → PLANNING → DEVELOP → DELIVERY
```

### 장점
- 폰트/터미널에 관계없이 일관된 렌더링
- 정보가 구조화되어 가독성 향상
- 수정/유지보수 용이
- 마크다운 미리보기에서 정상 표시

---

## 11. Progress Tracking (PROGRESS.md)

Skill 실행 시 진행 상태를 추적하여 **Compact 대비** 및 **병렬 작업**을 지원합니다.

### 목적

| 목적 | 설명 |
|------|------|
| **Compact 복구** | 세션 중단 시 상태 보존, 재개 가능 |
| **병렬 작업** | 독립적 태스크 식별 → 동시 실행 |
| **진행 가시화** | 현재 상태 한눈에 파악 |

### PROGRESS.md 템플릿

```yaml
# {Feature Name} Progress

## Status
current_phase: "SPEC"           # DISCOVERY | DESIGN | SPEC | PLANNING | DEVELOP | DELIVERY
updated_at: "2025-01-26T10:30"
estimated_completion: "60%"

## Completed
- [x] PLANNING.md 생성
- [x] PRD.md 작성 완료

## In Progress
- [ ] DDL.md 작성 중 (Task #3)

## Pending
- [ ] TECHSPEC.md
- [ ] TODOLIST.md
- [ ] 코드 구현

## Parallelizable Tasks
# 의존성 없이 동시 실행 가능한 태스크
parallel_group_1:
  - "Entity 생성 (UserEntity)"
  - "Entity 생성 (ProfileEntity)"
  # 서로 독립적 → 병렬 가능

parallel_group_2:
  - "Repository 인터페이스 구현"
  - "DTO 클래스 생성"
  # Entity 완료 후 병렬 가능

## Dependencies
# 순차 실행 필요
sequential:
  - "DDL.md" → "TECHSPEC.md"      # DDL 완료 후 TechSpec
  - "Service 구현" → "Handler 구현"  # Service 완료 후 Handler

## Context (Compact 복구용)
last_decision: "UserProfileEntity 분리 결정 (Option 2 선택)"
next_action: "DDL.md에서 user_profiles 테이블 설계"
blockers: []
notes: |
  - 이메일 중복 검사는 Service 레이어에서 처리
  - deletedAt soft delete 적용
```

### 병렬 작업 판단 기준

| 조건 | 병렬 가능? |
|------|-----------|
| 서로 다른 Entity | ✅ 가능 |
| 서로 다른 모듈 | ✅ 가능 |
| 같은 파일 수정 | ❌ 순차 |
| 의존 관계 있음 (A → B) | ❌ 순차 |
| Input/Output 공유 없음 | ✅ 가능 |

### 사용 시점

```markdown
## Skill 시작 시
1. PROGRESS.md 존재 확인
2. 있으면 → 상태 복구, 이어서 진행
3. 없으면 → 새로 생성

## Skill 완료 시
1. Completed 섹션 업데이트
2. In Progress → Pending 정리
3. Context 섹션 최신화

## Compact 대비
1. 핵심 결정사항 Context에 기록
2. next_action 명확히 작성
3. blockers 기록
```

### 위치

```
docs/features/{feature}/
├── PROGRESS.md       # ← 진행 상태 (Compact 대비)
├── PLANNING.md
├── PRD.md
├── DDL.md
├── TECHSPEC.md
└── TODOLIST.md
```

---

## 12. Progressive Disclosure

### 파일 구조

```
skill-name/
├── SKILL.md              # 핵심 워크플로우 (< 300줄 권장)
├── references/
│   ├── template.md       # 상세 템플릿
│   ├── patterns.md       # 코드 패턴
│   └── examples.md       # 사용 예시
└── scripts/              # 실행 스크립트 (선택)
```

### 분리 기준

| 위치 | 내용 | 기준 |
|------|------|------|
| SKILL.md | 핵심 워크플로우 | 항상 필요, < 300줄 |
| references/ | 상세 내용 | 필요할 때만 참조 |

**참조 방법:**
```markdown
**상세 패턴**: [references/patterns.md](references/patterns.md) 참조
```

---

## 13. 줄 수 제한

| 영역 | 권장 | 최대 |
|------|------|------|
| SKILL.md 전체 | 200줄 | 500줄 |
| Overview | 5줄 | 10줄 |
| Quick Start | 5줄 | 10줄 |
| Output Example | 15줄 | 30줄 |
| Troubleshooting | 10줄 | 20줄 |

---

## 14. CSO (Claude Search Optimization)

### Description 최적화
- **증상 키워드**: 에러 메시지, 증상 ("flaky", "N+1", "compile error")
- **도구 키워드**: 명령어, 라이브러리명 ("./gradlew", "ktlint")
- **동의어**: timeout/hang/freeze, cleanup/teardown

### 본문 최적화
- 검색 가능한 단어를 앞부분에 배치
- 에러 메시지 원문 포함
- 한글/영문 키워드 모두 포함

---

## 15. 완전한 예시: 실행형 Skill

```markdown
---
name: validate
description: "Use when verifying code quality after implementation. Runs compile check and ktlint. Triggers: /validate, 검증, 빌드 확인"
---

# Validate

## Overview
구현 완료 후 코드 품질 검증.
**Core principle:** Evidence before claims, always.

## When to Use
- `/implement` 완료 후
- PR 생성 전
- 코드 리뷰 전

## The Iron Law

\`\`\`
NO COMPLETION CLAIMS WITHOUT FRESH VERIFICATION EVIDENCE
\`\`\`

## Output Example

\`\`\`
📊 검증 중...

1️⃣ 컴파일 검사
./gradlew clean compileKotlin --warning-mode all
✅ BUILD SUCCESSFUL (0 warnings)

2️⃣ 코드 스타일 + 빌드 + 테스트
./gradlew ktlintFormat build test
✅ BUILD SUCCESSFUL

📋 검증 완료
\`\`\`

## Troubleshooting

| 문제 | 원인 | 해결 |
|------|------|------|
| SpringDoc 스키마 깨짐 | ResponseEntity 반환 | DTO 직접 반환 |
| 삭제된 데이터 조회됨 | deletedAt IS NULL 누락 | 쿼리 조건 추가 |

## Related Skills

| Skill | 관계 |
|-------|------|
| `/implement` | 선행: 코드 구현 |
| `/git` | 후행: 커밋/PR 생성 |
```

---

## 16. 체크리스트

### 새 Skill 작성

- [ ] YAML: `name` (하이픈-케이스), `description` ("Use when..." 시작)
- [ ] Overview: Core principle 포함
- [ ] When to Use: 전제조건 명시
- [ ] Core Content: 핵심 워크플로우
- [ ] Troubleshooting: 5-7개 (실행형)
- [ ] Related Skills: 선행/후행 skill
- [ ] 줄 수: < 300줄 권장, < 500줄 필수
- [ ] 코드 예시: `<Good>`/`<Bad>` 또는 ❌/✅ 형식

### Skill 실행 시 (필수)

- [ ] PROGRESS.md 확인/생성
- [ ] 병렬 가능 태스크 식별 (Parallelizable Tasks)
- [ ] 의존 관계 명시 (Dependencies)
- [ ] Context 섹션 최신화 (Compact 대비)
- [ ] next_action 명확히 기록

### 기존 Skill 개선

- [ ] Description이 "Use when..."으로 시작하는가?
- [ ] 워크플로우 요약이 description에 없는가?
- [ ] The Iron Law 필요한가? (규칙강제형)
- [ ] Output Example 있는가? (실행형)
- [ ] Troubleshooting 있는가?
- [ ] 상세 내용 references/로 분리 가능한가?
- [ ] Shalux-Mini 패턴 반영되어 있는가?

---

> **이 포맷은 anthropics/skills와 obra/superpowers 분석 기반**
> 새로운 패턴 발견 시 업데이트
