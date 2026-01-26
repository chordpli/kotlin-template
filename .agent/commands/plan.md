# /plan Command

기획 영역 오케스트레이터. 요구사항 발견(planning)과 비즈니스 정책 수립(policy)을 관리하고, 개발 준비가 되면 `/feature`로 핸드오프합니다.

## Usage

```bash
/plan {feature-name} --domain {domain}
```

## Arguments

| Argument | Required | Description |
|----------|----------|-------------|
| `feature-name` | Yes | 기능 이름 (예: email-verification) |
| `--domain` | Yes | 도메인 모듈명 (예: user, order) |
| `--skip-policy` | No | 정책 단계 건너뛰기 (단순 기능일 때) |

## Example

```bash
# 전체 기획 워크플로우
/plan email-verification --domain user

# 정책 없이 요구사항만
/plan simple-crud --domain product --skip-policy
```

## Workflow

```
/plan email-verification --domain user
    │
    ├─1→ PLANNING Phase
    │    • Discovery Questions (WHO/WHAT/WHY/HOW/EDGE)
    │    • 요구사항 발견 및 정리
    │    • 범위 정의
    │    → docs/user/email-verification/PLANNING.md
    │
    ├─2→ POLICY Phase (선택)
    │    • 비즈니스 규칙 정의 (CAVEV Model)
    │    • 정책 우선순위 설정
    │    • Edge Case 처리 방안
    │    → docs/user/email-verification/POLICY.md
    │
    └─3→ HANDOFF
         "개발을 시작하시겠습니까?"
         → Yes: /feature email-verification --domain user --from-plan
         → No: 기획 문서만 전달
```

## Output Structure

```
docs/{domain}/{feature}/
├── PLANNING.md      # 요구사항 발견 결과
├── POLICY.md        # 비즈니스 정책 (선택)
└── PROGRESS.yaml    # 진행 상태 추적
```

## Phase Details

### Phase 1: PLANNING

요구사항을 발견하고 정리합니다.

**Discovery Questions Framework**:

```yaml
WHO:
  - 이 기능의 주 사용자는?
  - 다른 이해관계자가 있나요?

WHAT:
  - 핵심 기능은 무엇인가요?
  - 어떤 데이터가 필요한가요?

WHY:
  - 이 기능이 왜 필요한가요?
  - 어떤 비즈니스 가치가 있나요?

HOW:
  - 기존 시스템과 어떻게 연동되나요?
  - 기술적 제약사항이 있나요?

EDGE:
  - 예외 상황은 어떻게 처리하나요?
  - 확장성 고려사항은?
```

**PLANNING.md 산출물**:
- 요구사항 목록 (R-001, R-002, ...)
- In/Out Scope 정의
- 이해관계자 목록
- 제약사항
- 열린 질문

### Phase 2: POLICY (선택)

비즈니스 규칙과 정책을 정의합니다.

**CAVEV Model**:

```yaml
C - Condition: 규칙이 적용되는 조건
A - Action: 조건 충족 시 수행할 행동
V - Value: 적용할 구체적인 값
E - Exception: 예외 상황
V - Validation: 검증 방법
```

**POLICY.md 산출물**:
- 비즈니스 규칙 목록 (POL-001, POL-002, ...)
- 정책 우선순위 (P1/P2/P3)
- Error Handling Policy
- Edge Case 처리 방안

### Phase 3: HANDOFF

기획 완료 후 개발 진행 여부를 확인합니다.

```
📋 기획이 완료되었습니다.

생성된 문서:
- docs/user/email-verification/PLANNING.md
- docs/user/email-verification/POLICY.md

개발을 시작하시겠습니까?
→ Yes: /feature 자동 실행
→ No: 기획 문서만 전달 (개발팀이 별도 진행)
```

## Progress Tracking

### PROGRESS.yaml

```yaml
orchestrator: plan
feature: email-verification
domain: user
current_phase: planning | policy | handoff

planning:
  status: pending | in_progress | completed
  output: docs/user/email-verification/PLANNING.md
  requirements_count: 5

policy:
  status: skipped | pending | in_progress | completed
  output: docs/user/email-verification/POLICY.md
  rules_count: 3

handoff:
  status: pending | completed
  proceed_to_feature: true | false

timestamps:
  started: 2024-01-15T10:00:00Z
  planning_completed: 2024-01-15T11:00:00Z
  policy_completed: 2024-01-15T12:00:00Z
```

## Completion Criteria

| Phase | Criteria |
|-------|----------|
| PLANNING | `PLANNING.md` 존재 + R-00X 포함 |
| POLICY | `POLICY.md` 존재 + POL-00X 포함 (선택) |
| HANDOFF | 사용자 확인 완료 |

## Validation Commands

```bash
# Planning 검증
test -f docs/{domain}/{feature}/PLANNING.md && \
  grep -q "R-00" docs/{domain}/{feature}/PLANNING.md && \
  echo "✅ PLANNING ready"

# Policy 검증 (선택)
test -f docs/{domain}/{feature}/POLICY.md && \
  grep -q "POL-00" docs/{domain}/{feature}/POLICY.md && \
  echo "✅ POLICY ready"
```

## When to Use /plan

| 상황 | 사용 여부 | 이유 |
|------|----------|------|
| 새 기능 (요구사항 불명확) | ✅ 사용 | 요구사항 발견 필요 |
| 복잡한 비즈니스 로직 | ✅ 사용 | 정책 정의 필요 |
| 단순 CRUD | ⚠️ 선택 | /feature 바로 시작 가능 |
| 버그 수정 | ❌ 불필요 | 직접 구현 |
| 리팩토링 | ❌ 불필요 | 직접 구현 |

## Related Commands

| Command | Relationship |
|---------|-------------|
| `/feature` | /plan 완료 후 자동 연결 가능 |
| `/tdd` | 개발 시 TDD 워크플로우 |

## Skill Chain

```
/plan
    │
    ├─ planning → PLANNING.md
    │
    ├─ policy   → POLICY.md (선택)
    │
    └─ handoff  → /feature 연결 또는 종료
```
