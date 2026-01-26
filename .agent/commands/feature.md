# /feature Command

개발 영역 오케스트레이터. 설계부터 PR 생성까지 전체 개발 워크플로우를 관리합니다.

## Usage

```bash
/feature {feature-name} --domain {domain}

# /plan에서 연결된 경우
/feature {feature-name} --domain {domain} --from-plan
```

## Arguments

| Argument | Required | Description |
|----------|----------|-------------|
| `feature-name` | Yes | 기능 이름 (예: email-verification) |
| `--domain` | Yes | 도메인 모듈명 (예: user, order) |
| `--from-plan` | No | /plan에서 핸드오프된 경우 (PLANNING.md, POLICY.md 참조) |
| `--start` | No | 시작 단계 (discovery, design, prd, ddl, techspec, todolist, implement) |
| `--skip` | No | 건너뛸 단계 (쉼표로 구분) |

## Workflow Phases

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           /feature                                       │
│                                                                         │
│  Phase 1: DISCOVERY (요구사항 명확화)                                   │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • /plan에서 온 경우: PLANNING.md, POLICY.md 확인                  │  │
│  │ • 직접 시작: 간단한 요구사항 질문                                 │  │
│  │ • 열린 질문 해결, 불명확한 부분 확인                              │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                                   ↓                                     │
│  Phase 2: DESIGN (설계)                                                 │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • 아키텍처 결정 (Hexagonal Pattern 적용)                          │  │
│  │ • 기술 스택 선택                                                  │  │
│  │ → DESIGN_NOTES.md 생성                                            │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                                   ↓                                     │
│  Phase 3: SPECIFICATION (명세)                                          │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • PRD.md: User Stories, Acceptance Criteria                       │  │
│  │ • DDL.md: Database Schema                                         │  │
│  │ • TECH_SPEC.md: API Endpoints, Error Handling                     │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                                   ↓                                     │
│  Phase 4: PLANNING (작업 분해)                                          │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • PR 단위로 작업 분해                                             │  │
│  │ • 의존성 분석                                                     │  │
│  │ → TODOLIST.md 생성                                                │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                                   ↓                                     │
│  Phase 5: DEVELOP (구현)                                                │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • TDD 워크플로우 (Red → Green → Refactor)                         │  │
│  │ • PR 단위 구현                                                    │  │
│  │ ⇄ validate (문제 시 수정 반복)                                    │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│                                   ↓                                     │
│  Phase 6: DELIVERY (배포 준비)                                          │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │ • 6-Layer Validation 통과                                         │  │
│  │ • PR 생성                                                         │  │
│  │ • 문서 최종 검토                                                  │  │
│  └───────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────┘
```

## Phase Details

### Phase 1: DISCOVERY

```yaml
From /plan:
  - PLANNING.md 요구사항 확인
  - POLICY.md 비즈니스 규칙 확인
  - 열린 질문 있으면 해결

Direct Start:
  질문 항목:
    - 핵심 기능은 무엇인가요?
    - 기존 시스템과 연동이 필요한가요?
    - 특별한 제약사항이 있나요?
```

### Phase 2: DESIGN

```yaml
Output: docs/{domain}/{feature}/DESIGN_NOTES.md

Activities:
  - Problem Statement 정의
  - Solution Options 제시 (최소 2개)
  - Hexagonal Architecture 적용 계획
  - 기술적 트레이드오프 분석

Completion:
  - DESIGN_NOTES.md 존재
  - 선택된 Option 명시
```

### Phase 3: SPECIFICATION

```yaml
Outputs:
  - docs/{domain}/{feature}/PRD.md
  - docs/{domain}/{feature}/DDL.md
  - docs/{domain}/{feature}/TECH_SPEC.md

PRD Activities:
  - User Stories (US-XXX)
  - Acceptance Criteria
  - Non-functional Requirements

DDL Activities:
  - Entity 정의
  - 관계 설계 (No @ManyToOne!)
  - Index 전략

TECH_SPEC Activities:
  - API Endpoints
  - Request/Response DTO
  - Error Codes (RFC 7807)
```

### Phase 4: PLANNING

```yaml
Output: docs/{domain}/{feature}/TODOLIST.md

Activities:
  - PR 단위로 작업 분해
  - 의존성 순서 결정
  - 각 PR의 범위와 목표 정의

PR Structure:
  - PR #1: Domain Layer (Entity, VO, Port)
  - PR #2: Application Layer (UseCase, Service)
  - PR #3: Adapter Layer (JPA, Controller)
  - PR #4: Integration & Testing
```

### Phase 5: DEVELOP

```yaml
Activities:
  - TODOLIST.md PR 순서대로 구현
  - TDD: Test First → Implement → Refactor
  - 각 PR 완료 시 validate 실행

Loop:
  implement → validate
      ↑          ↓
      └── 문제 시 ──┘
```

### Phase 6: DELIVERY

```yaml
Activities:
  - 6-Layer Validation 전체 통과 확인
  - PR 생성 (GitHub)
  - 코드 리뷰 준비
  - 문서 최종 점검

Completion:
  - 모든 테스트 통과
  - ktlint 검사 통과
  - Architecture 검사 통과
  - PR URL 생성
```

## Output Structure

```
docs/{domain}/{feature}/
├── PLANNING.md      # /plan에서 생성 또는 DISCOVERY에서 간단히
├── POLICY.md        # /plan에서 생성 (선택)
├── DESIGN_NOTES.md  # Phase 2: DESIGN
├── PRD.md           # Phase 3: SPECIFICATION
├── DDL.md           # Phase 3: SPECIFICATION
├── TECH_SPEC.md     # Phase 3: SPECIFICATION
├── TODOLIST.md      # Phase 4: PLANNING
└── PROGRESS.yaml    # 진행 상태 추적
```

## Progress Tracking

### PROGRESS.yaml

```yaml
orchestrator: feature
feature: {feature-name}
domain: {domain}
from_plan: true | false

current_phase: discovery | design | specification | planning | develop | delivery
current_step: design | prd | ddl | techspec | todolist | implement | validate

phases:
  discovery:
    status: completed
    planning_ref: docs/{domain}/{feature}/PLANNING.md
    policy_ref: docs/{domain}/{feature}/POLICY.md

  design:
    status: completed
    output: docs/{domain}/{feature}/DESIGN_NOTES.md
    selected_option: "Option A"

  specification:
    prd:
      status: completed
      output: docs/{domain}/{feature}/PRD.md
      user_stories_count: 5
    ddl:
      status: completed
      output: docs/{domain}/{feature}/DDL.md
      tables: [users, user_verifications]
    techspec:
      status: completed
      output: docs/{domain}/{feature}/TECH_SPEC.md
      endpoints_count: 4

  planning:
    status: completed
    output: docs/{domain}/{feature}/TODOLIST.md
    pr_count: 4

  develop:
    status: in_progress
    current_pr: 2
    completed_prs: [1]

  delivery:
    status: pending
    pr_url: null

timestamps:
  started: {ISO date}
  design_completed: {ISO date}
  specification_completed: {ISO date}
  planning_completed: {ISO date}
```

## Step Completion Criteria

| Step | Completion Check |
|------|------------------|
| discovery | 요구사항 명확, 열린 질문 해결 |
| design | `DESIGN_NOTES.md` + Option 선택 |
| prd | `PRD.md` + US-* 포함 |
| ddl | `DDL.md` + CREATE TABLE 포함 |
| techspec | `TECH_SPEC.md` + API Endpoint 포함 |
| todolist | `TODOLIST.md` + PR #1 포함 |
| implement | 빌드 성공 + 테스트 통과 |
| validate | 6-layer 검증 통과 |

## Agent Integration

| Phase | Agent | Purpose |
|-------|-------|---------|
| DESIGN | architect | 아키텍처 결정 |
| DEVELOP | tdd-guide | TDD 워크플로우 |
| DELIVERY | code-reviewer | 코드 리뷰 |

## Commands

```bash
# 새 기능 시작
/feature {name} --domain {domain}

# /plan에서 연결
/feature {name} --domain {domain} --from-plan

# 특정 단계부터 시작
/feature {name} --domain {domain} --start design

# 진행 상황 확인
/feature {name} --domain {domain} --status

# 현재 단계 계속
/feature {name} --domain {domain} --continue

# 특정 단계 재실행
/feature {name} --domain {domain} --redo techspec

# 특정 단계로 이동
/feature {name} --domain {domain} --goto implement
```

## Related Commands

| Command | Purpose |
|---------|---------|
| `/plan` | 기획 오케스트레이터 (선행) |
| `/tdd` | TDD 워크플로우 직접 시작 |
| `/arch-review` | 아키텍처 검토 |
| `/domain-create` | 새 도메인 모듈 생성 |

## Skill Chain

```
/plan (optional)
    ↓
/feature
    │
    ├─ discovery
    │
    ├─ design     → DESIGN_NOTES.md
    │
    ├─ prd        → PRD.md
    ├─ ddl        → DDL.md
    ├─ techspec   → TECH_SPEC.md
    │
    ├─ todolist   → TODOLIST.md
    │
    ├─ implement ⇄ validate
    │
    └─ PR 생성
```
