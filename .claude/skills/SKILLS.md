# Skills Master Index

이 프로젝트의 모든 skill과 워크플로우를 정의합니다.

## 🚀 Quick Start: Two Orchestrators

### `/plan` - 기획 영역

**요구사항 발견 + 비즈니스 정책 정의**

```bash
/plan {feature-name} --domain {domain}
# 또는: "기획해줘", "정책 수립해줘"
```

```
┌─────────────────────────────────────────────────────────────────────────┐
│                              /plan                                       │
│                                                                         │
│   Planning (필수)  →  Policy (선택)  →  "개발 시작하시겠습니까?"         │
│   (요구사항 발견)     (정책 수립)        → Yes: /feature 자동 연결        │
└─────────────────────────────────────────────────────────────────────────┘
```

### `/feature` - 개발 영역

**설계 → 구현 → 검증 → PR**

```bash
/feature {feature-name} --domain {domain}
# 또는: "개발해줘", "구현해줘"
```

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           /feature                                       │
│                                                                         │
│   Discovery → Design → PRD → DDL → TechSpec → TodoList → Implement → PR │
│   (명확화)   (설계)  (요구)  (DB)   (API)     (분할)    (구현⇄검증)      │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Skill Chain Overview

```
┌──────────────────────────────────────┐     ┌────────────────────────────────────────────────────────────────────┐
│              /plan                    │     │                           /feature                                 │
│                                       │     │                                                                    │
│  ┌──────────┐   ┌──────────┐         │     │  ┌────────┐   ┌───────┐   ┌──────┐   ┌──────────┐   ┌──────────┐  │
│  │ planning │ → │  policy  │  ──────────→  │  │ design │ → │  prd  │ → │ ddl  │ → │ techspec │ → │ todolist │  │
│  │(요구사항)│   │(정책,선택)│         │     │  │(설계)  │   │(요구) │   │(DB)  │   │(API)     │   │(분할)    │  │
│  └──────────┘   └──────────┘         │     │  └────────┘   └───────┘   └──────┘   └──────────┘   └──────────┘  │
│                                       │     │                                                            ↓      │
│  PLANNING.md    POLICY.md            │     │                                                     ┌────────────┐ │
│                                       │     │                                                 ┌──▶│ implement  │ │
└──────────────────────────────────────┘     │                                                 │   │(구현)      │ │
                                              │                                          수정   │   └────────────┘ │
                                              │                                          필요   │          ↓      │
                                              │                                                 └───│  validate  │ │
                                              │                                                     │(검증)      │ │
                                              │                                                     └────────────┘ │
                                              │                                                            ↓ 통과  │
                                              │                                                     ┌────────────┐ │
                                              │                                                     │  PR 생성   │ │
                                              │                                                     └────────────┘ │
                                              └────────────────────────────────────────────────────────────────────┘
```

## 문서별 작성자 / 독자

| 문서 | 작성자 | 주요 독자 | 목적 |
|------|--------|----------|------|
| **PLANNING.md** | 기획자/PM | 전체 (경영진, 개발, 디자인) | 기획↔개발 협업으로 요구사항 **발견** |
| **POLICY.md** | 기획자/PM/개발자 | 개발팀, 운영팀, 고객지원팀 | 비즈니스 **규칙** 및 운영 **정책** 정의 |
| **PRD.md** | 개발자 | 타직무 (프론트, 디자인, QA, 기획) | 개발자가 타직무와 요구사항 **공유** |
| **TECH_SPEC.md** | 개발자 | 개발팀 내부 | 기술적 구현 방법 **정의** |
| **DDL.md** | 개발자 | 개발팀 내부 | 데이터 구조 **설계** |

## Skill Registry

### Orchestrators

| Skill | Version | Output | Stages | 용도 |
|-------|---------|--------|--------|------|
| **`/plan`** | 1.0.0 | PLANNING.md, POLICY.md | planning → policy | 기획 영역 |
| **`/feature`** | 1.0.0 | 코드 + PR | discovery → ... → validate | 개발 영역 |

### Individual Skills

| Skill | Version | Output | Parent | Stage | Previous | Next |
|-------|---------|--------|--------|-------|----------|------|
| planning | 1.1.0 | PLANNING.md | /plan | 1 | - | policy |
| policy | 1.0.0 | POLICY.md | /plan | 2 | planning | /feature |
| design | 1.2.0 | DESIGN_NOTES.md | /feature | 1 | /plan | prd |
| prd | 1.2.0 | PRD.md | /feature | 2 | design | ddl |
| ddl | 1.2.0 | DDL.md | /feature | 3 | prd | techspec |
| techspec | 1.2.0 | TECH_SPEC.md | /feature | 4 | ddl | todolist |
| todolist | 1.2.0 | TODOLIST.md | /feature | 5 | techspec | implement |
| implement | 2.1.0 | 코드 | /feature | 6 | todolist | validate |
| validate | 1.1.0 | 검증 리포트 | /feature | 7 | implement | PR |

### Reference Skills (참조용)

| Skill | Purpose |
|-------|---------|
| kotlin-patterns | Kotlin 코딩 패턴 |
| hexagonal-patterns | 헥사고날 아키텍처 패턴 |
| tdd-workflow | TDD 워크플로우 |

### Standalone Skills (독립 실행)

| Skill | Purpose | 트리거 |
|-------|---------|--------|
| **review** | Git diff 기반 코드 리뷰 | `/review`, 코드 리뷰, PR 리뷰 |
| **security** | OWASP Top 10 보안 감사 | `/security`, 보안 검토, 취약점 분석 |

### Meta Skills (메타/유틸리티)

| Skill | Purpose |
|-------|---------|
| skill-creator | 새로운 skill 생성 가이드 |

## Context Handoff Flow

```
/plan 영역
─────────────────────────────────────────
planning
    │
    ├─▶ 전달: 요구사항(R-00X), 범위, 대상 도메인
    │
policy (선택)
    │
    ├─▶ 전달: 비즈니스 규칙(POL-00X), 정책 우선순위
    │
═══════════════════════════════════════════
    │
    ▼ "개발 시작하시겠습니까?" → Yes
═══════════════════════════════════════════
    │
/feature 영역
─────────────────────────────────────────
discovery (from-plan인 경우)
    │
    ├─▶ 전달: PLANNING.md, POLICY.md 확인 완료
    │
design
    │
    ├─▶ 전달: DESIGN_NOTES.md 위치, 솔루션 옵션, 제약사항
    │
prd
    │
    ├─▶ 전달: PRD.md 위치, Entity 목록, 데이터 요구사항
    │
ddl
    │
    ├─▶ 전달: DDL.md 위치, 테이블 목록, Entity 관계
    │
techspec
    │
    ├─▶ 전달: TECH_SPEC.md 위치, API 목록, 에러 처리 전략
    │
todolist
    │
    ├─▶ 전달: TODOLIST.md 위치, PR 번호, Focus 영역
    │
implement
    │
    ├─▶ 전달: 생성/수정 파일 목록, 대상 도메인, PR 범위
    │
validate
    │
    ├─▶ 문제 발견 시: implement로 돌아가 수정 (반복)
    │
    └─▶ 모두 통과 시: PR 생성 준비 완료
```

## Entry Points

### 추천 워크플로우

| 상황 | 시작 Skill | 이유 |
|------|------------|------|
| **새 기능 (기획부터)** | **`/plan`** | 요구사항 발견 + 정책 수립 → /feature 연결 |
| **요구사항 명확, 개발만** | **`/feature`** | 설계 → 구현 바로 진행 |
| **기획만 필요 (개발 별도)** | **`/plan`** | 기획 문서만 생성, 개발팀에 전달 |

### 개별 Skill 직접 사용

> 자연어로 요청하면 Claude가 해당 skill 실행

| 상황 | 요청 예시 | 이유 |
|------|----------|------|
| **기획 전체** | **"/plan", "기획해줘"** | planning + policy 통합 |
| 요구사항만 정리 | "planning", "요구사항 정리" | planning만 실행 |
| 정책만 수립 | "policy", "정책 수립해줘" | policy만 실행 |
| **개발 전체** | **"/feature", "개발해줘"** | design → PR 통합 |
| 설계 고민만 | "design 해줘" | 아키텍처 결정 |
| 요구사항 문서만 | "prd 작성해줘" | User Story 작성 |
| DB 스키마만 | "ddl 설계해줘" | 테이블 설계 |
| API 스펙만 | "techspec 작성해줘" | API 명세 정의 |
| 작업 분해만 | "todolist 만들어줘" | PR 단위 분할 |
| 구현만 | "implement 해줘" | 바로 코딩 |
| 검증만 | "validate 해줘" | 품질 검증 |

## Validation Commands

각 skill 완료 시 실행할 검증 명령어:

```bash
# /plan 영역

# planning
test -f docs/{domain}/{feature}/PLANNING.md && \
  grep -q "R-00" docs/{domain}/{feature}/PLANNING.md && \
  echo "✅ PLANNING ready"

# policy (선택)
test -f docs/{domain}/{feature}/POLICY.md && \
  grep -q "POL-00" docs/{domain}/{feature}/POLICY.md && \
  echo "✅ POLICY ready" || echo "ℹ️ POLICY not created (optional)"

# /feature 영역

# design
test -f docs/{domain}/{feature}/DESIGN_NOTES.md && \
  grep -q "Problem Statement" docs/{domain}/{feature}/DESIGN_NOTES.md && \
  echo "✅ READY FOR prd"

# prd
test -f docs/{domain}/{feature}/PRD.md && \
  grep -q "US-" docs/{domain}/{feature}/PRD.md && \
  echo "✅ READY FOR ddl"

# ddl
test -f docs/{domain}/{feature}/DDL.md && \
  grep -q "CREATE TABLE" docs/{domain}/{feature}/DDL.md && \
  echo "✅ READY FOR techspec"

# techspec
test -f docs/{domain}/{feature}/TECH_SPEC.md && \
  grep -qE "(GET|POST|PUT|PATCH|DELETE)" docs/{domain}/{feature}/TECH_SPEC.md && \
  echo "✅ READY FOR todolist"

# todolist
test -f docs/{domain}/{feature}/TODOLIST.md && \
  grep -q "PR #" docs/{domain}/{feature}/TODOLIST.md && \
  echo "✅ READY FOR implement"

# implement & validate
./gradlew ktlintFormat compileKotlin --warning-mode all test && \
  echo "✅ READY FOR PR"
```

## Skip Patterns

일부 skill을 건너뛸 수 있는 경우:

| 건너뛰기 | 조건 | 주의사항 |
|----------|------|----------|
| /plan 전체 | 요구사항이 매우 명확할 때 | /feature 바로 시작 가능 |
| policy | 비즈니스 규칙 불필요 | 단순 기능은 스킵 |
| design | 요구사항이 매우 명확할 때 | 복잡한 기능은 설계 필수 |
| prd | 기술적 변경만 필요할 때 | 사용자 영향 있으면 작성 |
| ddl | DB 변경 없을 때 | API만 변경 시 |
| techspec | 단순 CRUD일 때 | 복잡한 비즈니스 로직 있으면 작성 |

## Output Documents

```
docs/{domain}/{feature}/
├── PLANNING.md       # /plan → planning 산출물
├── POLICY.md         # /plan → policy 산출물 (선택)
├── DESIGN_NOTES.md   # /feature → design 산출물
├── PRD.md            # /feature → prd 산출물
├── DDL.md            # /feature → ddl 산출물
├── TECH_SPEC.md      # /feature → techspec 산출물
├── TODOLIST.md       # /feature → todolist 산출물
└── PROGRESS.yaml     # 진행 상태 추적
```

## References

| 문서 | 내용 |
|------|------|
| `CLAUDE.md` (root) | 프로젝트 전체 가이드 |
| `docs/ARCHITECTURE.md` | 아키텍처 상세 |
| `modules/domains/user/` | 참조 구현 (User Domain) |
| `kotlin-patterns/SKILL.md` | Kotlin 코딩 패턴 |
| `hexagonal-patterns/SKILL.md` | 헥사고날 패턴 |
| `tdd-workflow/SKILL.md` | TDD 워크플로우 |
| `implement/references/PATTERNS.md` | 코드 패턴 레퍼런스 |
| `.claude/rules/` | 아키텍처, 보안, 스타일, 테스트 규칙 |
| `.claude/hooks/` | 자동화 훅 스크립트 |
