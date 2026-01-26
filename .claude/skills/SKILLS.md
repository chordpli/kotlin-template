# Skills Master Index

이 프로젝트의 모든 skill과 워크플로우를 정의합니다.

## Quick Start

### `/plan` - 기획 영역

```bash
/plan {feature-name} --domain {domain}
```

**워크플로우**: planning(필수) → policy(선택) → "개발 시작?" → Yes: `/feature` 연결

### `/feature` - 개발 영역

```bash
/feature {feature-name} --domain {domain}
```

**워크플로우**: Discovery → Design → PRD → DDL → TechSpec → TodoList → Implement ⇄ Validate → PR

> ⚠️ **Implement 단계는 TDD 필수** - [tdd-workflow](./tdd-workflow/SKILL.md) 참조

---

## PROGRESS.md 관리 (필수)

> **⚠️ MANDATORY**: 어떤 skill 작업을 시작하든, **PROGRESS.md를 먼저 작성/업데이트**해야 해요.

| 상황 | 액션 |
|------|------|
| Skill 작업 시작 | PROGRESS.md 생성 (없으면), status → `🟡 in-progress` |
| Skill 작업 완료 | status → `✅ done` |
| 작업 건너뛰기 | status → `🟢 skip` + 사유 |

> 📖 **형식**: [references/PROGRESS_FORMAT.md](./references/PROGRESS_FORMAT.md)

---

## Skill Chain

### `/plan` 영역

| # | Skill | Output | 설명 |
|---|-------|--------|------|
| 1 | **planning** | PLANNING.md | 요구사항 발견 (필수) |
| 2 | **policy** | POLICY.md | 비즈니스 규칙 정의 (선택) |

완료 후 → "개발 시작하시겠습니까?" → Yes: `/feature`로 핸드오프

### `/feature` 영역

| # | Skill | Output | 설명 |
|---|-------|--------|------|
| 1 | discovery | - | from-plan인 경우: PLANNING.md, POLICY.md 확인 |
| 2 | **design** | DESIGN_NOTES.md | 아키텍처 결정, 솔루션 옵션 분석 |
| 3 | **prd** | PRD.md | User Story, Acceptance Criteria |
| 4 | **ddl** | DDL.md | 테이블 스키마, Flyway 마이그레이션 |
| 5 | **techspec** | TECH_SPEC.md | API 엔드포인트, Port 인터페이스 |
| 6 | **todolist** | TODOLIST.md | PR 단위 작업 분해 |
| 7 | **implement** | 코드 | ⚠️ TDD 필수 (🔴→🟢→🔵 반복) |
| 8 | **validate** | 검증 리포트 | 6-Layer Validation |
| 9 | PR | Pull Request | implement ⇄ validate 통과 후 생성 |

**반복 구간**: implement와 validate는 검증 실패 시 반복

---

## Context Handoff

각 skill은 다음 skill에 정보를 전달해요.

### `/plan` → `/feature`

| From | To | 전달 내용 |
|------|-----|----------|
| planning | policy | 요구사항(R-00X), 범위, 대상 도메인 |
| policy | /feature | 비즈니스 규칙(POL-00X), 정책 우선순위 |

### `/feature` 내부

| From | To | 전달 내용 |
|------|-----|----------|
| discovery | design | PLANNING.md, POLICY.md 확인 완료 |
| design | prd | DESIGN_NOTES.md 위치, 솔루션 옵션, 제약사항 |
| prd | ddl | PRD.md 위치, Entity 목록, 데이터 요구사항 |
| ddl | techspec | DDL.md 위치, 테이블 목록, Entity 관계 |
| techspec | todolist | TECH_SPEC.md 위치, API 목록, 에러 처리 전략 |
| todolist | implement | TODOLIST.md 위치, PR 번호, Focus 영역 |
| implement | validate | 생성/수정 파일 목록, 대상 도메인, PR 범위 |
| validate | implement | 문제 발견 시: 수정 필요 사항 (반복) |
| validate | PR | 모두 통과 시: PR 생성 준비 완료 |

---

## Skill Registry

### Orchestrators

| Skill | Output | 용도 |
|-------|--------|------|
| `/plan` | PLANNING.md, POLICY.md | 기획 영역 (planning → policy) |
| `/feature` | 코드 + PR | 개발 영역 (design → ... → PR) |

### Workflow Skills

| Skill | Output | Previous → Next |
|-------|--------|-----------------|
| planning | PLANNING.md | - → policy |
| policy | POLICY.md | planning → /feature |
| design | DESIGN_NOTES.md | /plan → prd |
| prd | PRD.md | design → ddl |
| ddl | DDL.md | prd → techspec |
| techspec | TECH_SPEC.md | ddl → todolist |
| todolist | TODOLIST.md | techspec → implement |
| implement | 코드 | todolist → validate |
| validate | 검증 리포트 | implement → PR (또는 implement로 반복) |

### Reference Skills (참조용)

| Skill | Purpose |
|-------|---------|
| kotlin-patterns | Kotlin 코딩 패턴 |
| hexagonal-patterns | 헥사고날 아키텍처 패턴 |
| tdd-workflow | TDD 워크플로우 (implement 필수 참조) |

### Standalone Skills (독립 실행)

| Skill | Purpose | 트리거 |
|-------|---------|--------|
| review | Git diff 기반 코드 리뷰 | `/review`, 코드 리뷰 |
| security | OWASP Top 10 보안 감사 | `/security`, 보안 검토 |

### Meta Skills

| Skill | Purpose |
|-------|---------|
| skill-creator | 새로운 skill 생성 가이드 |

---

## 문서별 작성자/독자

| 문서 | 작성자 | 주요 독자 | 목적 |
|------|--------|----------|------|
| PLANNING.md | 기획자/PM | 전체 | 요구사항 발견 |
| POLICY.md | 기획자/PM/개발자 | 개발팀, 운영팀 | 비즈니스 규칙 정의 |
| PRD.md | 개발자 | 타직무 | 요구사항 공유 |
| TECH_SPEC.md | 개발자 | 개발팀 | 기술적 구현 방법 |
| DDL.md | 개발자 | 개발팀 | 데이터 구조 설계 |

---

## Entry Points

| 상황 | 시작 Skill | 이유 |
|------|------------|------|
| 새 기능 (기획부터) | `/plan` | 요구사항 발견 + 정책 → /feature 연결 |
| 요구사항 명확, 개발만 | `/feature` | 설계 → 구현 바로 진행 |
| 기획만 필요 | `/plan` | 기획 문서만 생성 |

### 개별 Skill 직접 사용

| 요청 예시 | 실행 Skill |
|----------|-----------|
| "기획해줘", "/plan" | planning + policy |
| "개발해줘", "/feature" | design → PR |
| "design 해줘" | design만 |
| "prd 작성해줘" | prd만 |
| "ddl 설계해줘" | ddl만 |
| "techspec 작성해줘" | techspec만 |
| "todolist 만들어줘" | todolist만 |
| "implement 해줘" | implement만 |
| "validate 해줘" | validate만 |

---

## Skip Patterns

| 건너뛰기 | 조건 | 주의사항 |
|----------|------|----------|
| /plan 전체 | 요구사항이 매우 명확 | /feature 바로 시작 |
| policy | 비즈니스 규칙 불필요 | 단순 기능은 스킵 |
| design | 요구사항이 매우 명확 | 복잡한 기능은 필수 |
| prd | 기술적 변경만 | 사용자 영향 있으면 작성 |
| ddl | DB 변경 없음 | API만 변경 시 |
| techspec | 단순 CRUD | 복잡한 로직 있으면 작성 |

---

## Validation Commands

```bash
# /plan
test -f docs/{domain}/{feature}/PLANNING.md && grep -q "R-00" docs/{domain}/{feature}/PLANNING.md && echo "✅ PLANNING"
test -f docs/{domain}/{feature}/POLICY.md && grep -q "POL-00" docs/{domain}/{feature}/POLICY.md && echo "✅ POLICY"

# /feature
test -f docs/{domain}/{feature}/DESIGN_NOTES.md && echo "✅ DESIGN"
test -f docs/{domain}/{feature}/PRD.md && grep -q "US-" docs/{domain}/{feature}/PRD.md && echo "✅ PRD"
test -f docs/{domain}/{feature}/DDL.md && grep -q "CREATE TABLE" docs/{domain}/{feature}/DDL.md && echo "✅ DDL"
test -f docs/{domain}/{feature}/TECH_SPEC.md && grep -qE "(GET|POST|PUT)" docs/{domain}/{feature}/TECH_SPEC.md && echo "✅ TECHSPEC"
test -f docs/{domain}/{feature}/TODOLIST.md && grep -q "PR #" docs/{domain}/{feature}/TODOLIST.md && echo "✅ TODOLIST"
./gradlew ktlintFormat compileKotlin test && echo "✅ IMPLEMENT & VALIDATE"
```

---

## Output Documents

모든 문서는 `docs/{domain}/{feature}/`에 생성:

| 문서 | Skill | 필수 |
|------|-------|------|
| PLANNING.md | planning | ✅ |
| POLICY.md | policy | 선택 |
| DESIGN_NOTES.md | design | ✅ |
| PRD.md | prd | ✅ |
| DDL.md | ddl | ✅ |
| TECH_SPEC.md | techspec | ✅ |
| TODOLIST.md | todolist | ✅ |
| PROGRESS.yaml | (자동) | ✅ |

---

## References

| 문서 | 내용 |
|------|------|
| `PROGRESS.md` | Skill 작업 진행 상황 추적 (필수) |
| `references/PROGRESS_FORMAT.md` | PROGRESS.md 작성 형식 |
| `CLAUDE.md` (root) | 프로젝트 전체 가이드 |
| `docs/ARCHITECTURE.md` | 아키텍처 상세 |
| `modules/domains/user/` | 참조 구현 (User Domain) |
| `kotlin-patterns/SKILL.md` | Kotlin 코딩 패턴 |
| `hexagonal-patterns/SKILL.md` | 헥사고날 패턴 |
| `tdd-workflow/SKILL.md` | TDD 워크플로우 |
| `implement/references/PATTERNS.md` | 코드 패턴 레퍼런스 |
| `.claude/rules/` | 아키텍처, 보안, 스타일, 테스트 규칙 |
