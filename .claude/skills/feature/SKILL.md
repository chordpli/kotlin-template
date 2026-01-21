---
name: feature
description: "Development orchestrator for Kotlin/Spring Boot hexagonal projects. Runs full development cycle: design → prd → ddl → techspec → todolist → implement → validate → PR. Triggers: 개발해줘, 구현해줘, feature, 기능 개발, 코딩 시작"
---

# /feature Orchestrator Skill

## Purpose

개발 영역 오케스트레이터. 설계부터 PR 생성까지 전체 개발 사이클을 순차적으로 진행합니다.

## Workflow

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           /feature                                       │
│                                                                         │
│  Phase 1: DISCOVERY (from-plan인 경우)                                  │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • PLANNING.md 확인                                                │  │
│  │ • POLICY.md 확인 (있는 경우)                                      │  │
│  │ • 요구사항 명확화                                                 │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                           ↓                                             │
│  Phase 2: DESIGN                                                        │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • 아키텍처 결정                                                   │  │
│  │ • 솔루션 옵션 분석                                                │  │
│  │ → DESIGN_NOTES.md 생성                                            │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                           ↓                                             │
│  Phase 3: PRD                                                           │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • User Story 작성                                                 │  │
│  │ • Acceptance Criteria 정의                                        │  │
│  │ → PRD.md 생성                                                     │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                           ↓                                             │
│  Phase 4: DDL                                                           │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • 테이블 스키마 설계                                              │  │
│  │ • Flyway 마이그레이션                                             │  │
│  │ → DDL.md 생성                                                     │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                           ↓                                             │
│  Phase 5: TECHSPEC                                                      │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • API 엔드포인트 설계                                             │  │
│  │ • Port 인터페이스 정의                                            │  │
│  │ → TECH_SPEC.md 생성                                               │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                           ↓                                             │
│  Phase 6: TODOLIST                                                      │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • PR 단위 작업 분해                                               │  │
│  │ • 의존성 정리                                                     │  │
│  │ → TODOLIST.md 생성                                                │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                           ↓                                             │
│  Phase 7: IMPLEMENT ⇄ VALIDATE (반복)                                   │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • TDD 기반 코드 구현                                              │  │
│  │ • 6-Layer 검증                                                    │  │
│  │ • 검증 실패 시 수정 후 재검증                                     │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                           ↓ 모두 통과                                   │
│  Phase 8: PR                                                            │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • PR 생성                                                         │  │
│  │ • 코드 리뷰 준비                                                  │  │
│  └───────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────┘
```

## Usage

```bash
/feature {feature-name} --domain {domain}

# Examples
/feature email-verification --domain user
/feature order-payment --domain order

# /plan에서 핸드오프 받은 경우
/feature email-verification --domain user --from-plan
```

## Arguments

| Argument | Required | Description |
|----------|----------|-------------|
| `feature-name` | Yes | 기능 이름 (예: email-verification) |
| `--domain` | Yes | 도메인 모듈명 (예: user, order) |
| `--from-plan` | No | /plan에서 핸드오프 받은 경우 |
| `--skip-design` | No | 설계 단계 건너뛰기 |
| `--skip-prd` | No | PRD 단계 건너뛰기 |

## Phase Details

각 Phase의 세부 내용은 개별 skill 문서를 참조:

| Phase | Skill | Output |
|-------|-------|--------|
| Discovery | (내장) | 요구사항 명확화 |
| Design | [design](./design/SKILL.md) | DESIGN_NOTES.md |
| PRD | [prd](./prd/SKILL.md) | PRD.md |
| DDL | [ddl](./ddl/SKILL.md) | DDL.md |
| TechSpec | [techspec](./techspec/SKILL.md) | TECH_SPEC.md |
| TodoList | [todolist](./todolist/SKILL.md) | TODOLIST.md |
| Implement | [implement](./implement/SKILL.md) | 코드 |
| Validate | [validate](./validate/SKILL.md) | 검증 리포트 |

## Integration with /plan

```
/plan 완료 후 "개발 시작" 선택 시:

1. Context 수신:
   - PLANNING.md 위치
   - POLICY.md 위치 (있는 경우)
   - 요구사항 ID 목록 (R-00X)
   - 정책 ID 목록 (POL-00X)

2. Discovery Phase:
   - PLANNING.md에서 요구사항 추출
   - POLICY.md에서 비즈니스 규칙 추출
   - 개발 범위 확정

3. Design Phase부터 진행
```

## Hexagonal Architecture Alignment

```
/feature 산출물 → Hexagonal Layer 매핑

DESIGN_NOTES.md  → 전체 아키텍처 결정
PRD.md           → Domain Model 도출
DDL.md           → JPA Entity 설계
TECH_SPEC.md     → Port/Adapter 설계
TODOLIST.md      → PR 단위 구현 계획
implement        → 실제 코드 구현
validate         → 아키텍처 규칙 검증
```

## Progress Tracking

### PROGRESS.yaml

```yaml
orchestrator: feature
feature: {feature-name}
domain: {domain}
from_plan: true | false
current_phase: discovery | design | prd | ddl | techspec | todolist | implement | validate | pr

phases:
  discovery:
    status: skipped | completed
  design:
    status: pending | in_progress | completed
    output: docs/{domain}/{feature}/DESIGN_NOTES.md
  prd:
    status: pending | in_progress | completed
    output: docs/{domain}/{feature}/PRD.md
  ddl:
    status: pending | in_progress | completed
    output: docs/{domain}/{feature}/DDL.md
  techspec:
    status: pending | in_progress | completed
    output: docs/{domain}/{feature}/TECH_SPEC.md
  todolist:
    status: pending | in_progress | completed
    output: docs/{domain}/{feature}/TODOLIST.md
  implement:
    status: pending | in_progress | completed
    current_pr: 1
  validate:
    status: pending | in_progress | completed
    layers_passed: [1, 2, 3, 4, 5, 6]
  pr:
    status: pending | completed
    pr_url: null

timestamps:
  started: {ISO date}
  completed: {ISO date}
```

## Related Skills

| Skill | Relationship |
|-------|-------------|
| /plan | 선행 오케스트레이터 (기획) |
| design | Phase 2 |
| prd | Phase 3 |
| ddl | Phase 4 |
| techspec | Phase 5 |
| todolist | Phase 6 |
| implement | Phase 7a |
| validate | Phase 7b |
