---
name: plan
description: "Requirements discovery and business policy orchestrator for Kotlin/Spring Boot hexagonal projects. Triggers: 기획, 요구사항 발견, 비즈니스 정책, plan"
---

# /plan Orchestrator Skill

## Purpose

기획 영역 오케스트레이터. 요구사항 발견(planning)과 비즈니스 정책 수립(policy)을 순차적으로 진행하고, 개발 준비가 되면 `/feature`로 핸드오프합니다.

## Quick Start

```bash
/plan email-verification --domain user

# 정책 단계 건너뛰기
/plan email-verification --domain user --skip-policy
```

## Output Example

```
━━━ /plan email-verification --domain user ━━━━━━━━━━━━━━━━━━━

📋 Phase 1: PLANNING
   🔍 Discovery Questions 진행 중...

   [WHO] 이 기능의 주 사용자는 누구인가요?
   → 회원가입 사용자, 비밀번호 재설정 사용자

   [WHAT] 핵심 기능은 무엇인가요?
   → 이메일 인증 코드 발송, 코드 검증, 만료 처리

   ✅ PLANNING.md 생성 완료
   → docs/user/email-verification/PLANNING.md
   → 요구사항 3개 식별 (R-001 ~ R-003)

📋 Phase 2: POLICY
   🔍 Business Rules 정의 중...

   ✅ POLICY.md 생성 완료
   → docs/user/email-verification/POLICY.md
   → 정책 4개 정의 (POL-001 ~ POL-004)

📋 Phase 3: HANDOFF
   📋 기획이 완료되었습니다.

   생성된 문서:
   - docs/user/email-verification/PLANNING.md
   - docs/user/email-verification/POLICY.md

   개발을 시작하시겠습니까?
   → [Yes] /feature 자동 연결
   → [No] 기획 문서만 전달

✅ /plan 완료! 선택에 따라 /feature로 핸드오프됩니다.
```

## Workflow

```
┌─────────────────────────────────────────────────────────────┐
│                        /plan                                 │
│                                                             │
│  Phase 1: PLANNING (필수)                                   │
│  ┌───────────────────────────────────────────────────────┐  │
│  │ • 요구사항 발견 (Discovery Questions)                 │  │
│  │ • 범위 정의 (Scope Definition)                        │  │
│  │ • 이해관계자 식별                                     │  │
│  │ → PLANNING.md 생성                                    │  │
│  └───────────────────────────────────────────────────────┘  │
│                           ↓                                 │
│  Phase 2: POLICY (선택)                                     │
│  ┌───────────────────────────────────────────────────────┐  │
│  │ • 비즈니스 규칙 정의                                  │  │
│  │ • 정책 우선순위 설정                                  │  │
│  │ • Edge Case 처리 방안                                 │  │
│  │ → POLICY.md 생성                                      │  │
│  └───────────────────────────────────────────────────────┘  │
│                           ↓                                 │
│  Phase 3: HANDOFF                                           │
│  ┌───────────────────────────────────────────────────────┐  │
│  │ "개발을 시작하시겠습니까?"                            │  │
│  │ → Yes: /feature 자동 연결                             │  │
│  │ → No: 기획 문서만 전달                                │  │
│  └───────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

## Usage

```bash
/plan {feature-name} --domain {domain}

# Examples
/plan email-verification --domain user
/plan order-payment --domain order
```

## Arguments

| Argument | Required | Description |
|----------|----------|-------------|
| `feature-name` | Yes | 기능 이름 (예: email-verification) |
| `--domain` | Yes | 도메인 모듈명 (예: user, order) |
| `--skip-policy` | No | 정책 단계 건너뛰기 |

## Phase 1: PLANNING

### Discovery Questions Framework

```yaml
WHO:
  - 이 기능의 주 사용자는 누구인가요?
  - 다른 이해관계자가 있나요?

WHAT:
  - 핵심 기능은 무엇인가요?
  - 어떤 데이터가 필요한가요?
  - 예상 결과물은 무엇인가요?

WHY:
  - 이 기능이 왜 필요한가요?
  - 어떤 문제를 해결하나요?
  - 비즈니스 가치는 무엇인가요?

HOW:
  - 기존 시스템과 어떻게 연동되나요?
  - 기술적 제약사항이 있나요?
  - 성능 요구사항이 있나요?

EDGE:
  - 예외 상황은 어떻게 처리하나요?
  - 실패 시 대응 방안은?
  - 확장성 고려사항은?
```

### PLANNING.md Template

```markdown
# {Feature} Planning

## Overview
- **Feature**: {feature-name}
- **Domain**: {domain}
- **Created**: {date}
- **Status**: Draft | Review | Approved

## Requirements

### R-001: {Requirement Title}
- **Priority**: High | Medium | Low
- **Description**: {description}
- **Acceptance Criteria**:
  - [ ] {criteria 1}
  - [ ] {criteria 2}

## Scope

### In Scope
- {item 1}
- {item 2}

### Out of Scope
- {item 1}
- {item 2}

## Stakeholders
| Role | Responsibility |
|------|---------------|
| {role} | {responsibility} |

## Constraints
- {constraint 1}
- {constraint 2}

## Open Questions
- [ ] {question 1}
- [ ] {question 2}
```

## Phase 2: POLICY (Optional)

### Business Rules Framework

```yaml
CONDITION:
  - 규칙이 적용되는 조건

ACTION:
  - 조건 충족 시 수행할 행동

VALUE:
  - 적용할 값이나 계산식

EDGE:
  - 예외 케이스 처리
```

### POLICY.md Template

```markdown
# {Feature} Policy

## Overview
- **Feature**: {feature-name}
- **Domain**: {domain}
- **Version**: 1.0.0

## Business Rules

### POL-001: {Policy Title}
- **Priority**: P1 | P2 | P3
- **Condition**: {when this rule applies}
- **Action**: {what happens}
- **Value**: {specific values or calculations}
- **Edge Cases**:
  - {case 1}: {handling}
  - {case 2}: {handling}

## Policy Matrix

| Policy ID | Condition | Action | Priority |
|-----------|-----------|--------|----------|
| POL-001 | {condition} | {action} | P1 |

## Validation Rules
- {rule 1}
- {rule 2}

## Error Handling Policy
| Error Type | Response | Recovery |
|------------|----------|----------|
| {type} | {response} | {recovery} |
```

## Phase 3: HANDOFF

### Handoff Checklist

```yaml
Planning:
  - [ ] PLANNING.md 작성 완료
  - [ ] 모든 요구사항 R-00X 번호 부여
  - [ ] 범위 명확히 정의
  - [ ] 이해관계자 확인

Policy (if applicable):
  - [ ] POLICY.md 작성 완료
  - [ ] 비즈니스 규칙 POL-00X 번호 부여
  - [ ] Edge Case 처리 방안 정의
  - [ ] 우선순위 설정

Ready for Development:
  - [ ] 열린 질문 모두 해결
  - [ ] 기술적 제약사항 파악
  - [ ] 개발 시작 승인
```

### Handoff Question

```
📋 기획이 완료되었습니다.

생성된 문서:
- docs/{domain}/{feature}/PLANNING.md
- docs/{domain}/{feature}/POLICY.md (if created)

개발을 시작하시겠습니까?
→ Yes: /feature {feature-name} --domain {domain} 자동 실행
→ No: 기획 문서만 전달 (개발팀이 별도 진행)
```

## Progress Tracking

### PROGRESS.yaml

```yaml
orchestrator: plan
feature: {feature-name}
domain: {domain}
current_phase: planning | policy | handoff

planning:
  status: pending | in_progress | completed
  output: docs/{domain}/{feature}/PLANNING.md
  requirements_count: 0

policy:
  status: skipped | pending | in_progress | completed
  output: docs/{domain}/{feature}/POLICY.md
  rules_count: 0

handoff:
  status: pending | completed
  proceed_to_feature: true | false

timestamps:
  started: {ISO date}
  planning_completed: {ISO date}
  policy_completed: {ISO date}
  handoff_completed: {ISO date}
```

## Integration with /feature

```
/plan 완료 후 "개발 시작" 선택 시:

1. Context 전달:
   - PLANNING.md 위치
   - POLICY.md 위치 (있는 경우)
   - 요구사항 ID 목록 (R-00X)
   - 정책 ID 목록 (POL-00X)

2. /feature 자동 실행:
   /feature {feature-name} --domain {domain} --from-plan

3. /feature에서 활용:
   - PLANNING.md → PRD.md 작성 시 참조
   - POLICY.md → 비즈니스 로직 구현 시 참조
```

## Kotlin Hexagonal Considerations

### Domain Mapping

```
PLANNING.md 요구사항 → PRD User Stories
                    → Domain Model 도출

POLICY.md 비즈니스 규칙 → Domain Service 로직
                       → Validation Rules
                       → Error Handling
```

### Architecture Alignment

```yaml
Planning Phase에서 고려:
  - 어떤 Domain에 속하는가?
  - 새로운 Aggregate Root가 필요한가?
  - 기존 Entity와 관계는?

Policy Phase에서 고려:
  - 어떤 Port가 필요한가?
  - 외부 시스템 연동이 있는가?
  - 트랜잭션 범위는?
```

## ✅ 완료 조건

```bash
# 1. PLANNING.md 생성 확인
test -f docs/{domain}/{feature}/PLANNING.md && echo "✅ PLANNING.md exists"

# 2. 요구사항 ID 부여 확인
grep -c "R-[0-9]\{3\}" docs/{domain}/{feature}/PLANNING.md

# 3. POLICY.md 생성 확인 (선택)
test -f docs/{domain}/{feature}/POLICY.md && echo "✅ POLICY.md exists"

# 4. 정책 ID 부여 확인 (선택)
grep -c "POL-[0-9]\{3\}" docs/{domain}/{feature}/POLICY.md
```

**검증 One-liner:**
```bash
ls docs/{domain}/{feature}/PLANNING.md && grep -q "R-001" docs/{domain}/{feature}/PLANNING.md && echo "✅ PLAN COMPLETE"
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| 요구사항이 너무 모호함 | Discovery Questions 부족 | WHO/WHAT/WHY/HOW/EDGE 프레임워크 재적용 |
| 범위가 계속 확장됨 | Scope 정의 미흡 | In/Out of Scope 명확히 구분, 별도 기능으로 분리 |
| 정책 간 충돌 | 우선순위 미설정 | P1/P2/P3 우선순위 재검토, Policy Matrix 업데이트 |
| Edge Case 누락 | 시나리오 분석 부족 | `/policy`로 상세 분석, Error Handling Policy 보완 |
| Handoff 후 요구사항 변경 | 기획 승인 프로세스 미흡 | PLANNING.md Status를 Approved로 변경 후 진행 |
| 기술적 제약사항 미파악 | Architecture Alignment 누락 | 개발팀과 사전 협의, Constraints 섹션 보완 |
| 이해관계자 누락 | Stakeholder 분석 부족 | Stakeholders 테이블 재검토, RACI Matrix 작성 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/planning` | Phase 1 세부 실행 (요구사항 발견) |
| `/policy` | Phase 2 세부 실행 (비즈니스 규칙) |
| `/feature` | Handoff 대상 오케스트레이터 |
| `/design` | /feature의 첫 단계 (설계) |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)
