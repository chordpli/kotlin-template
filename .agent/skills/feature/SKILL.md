---
name: feature
description: "Development orchestrator for Kotlin/Spring Boot hexagonal projects. Runs full development cycle: design → prd → ddl → techspec → todolist → implement → validate → PR. Triggers: 개발해줘, 구현해줘, feature, 기능 개발, 코딩 시작"
---

# /feature Orchestrator Skill

개발 영역 오케스트레이터. 설계부터 PR 생성까지 전체 개발 사이클을 순차 진행.

**Core principle:** Orchestrate, don't improvise.

## Quick Start

```bash
/feature email-verification --domain user
/feature email-verification --domain user --from-plan  # /plan에서 핸드오프
```

## Workflow

**전체 흐름**: Discovery → Design → PRD → DDL → TechSpec → TodoList → Implement ⇄ Validate → PR

| Phase | Skill | Output | 작업 내용 |
|-------|-------|--------|----------|
| 1 | Discovery | - | from-plan: PLANNING.md, POLICY.md 확인 |
| 2 | Design | DESIGN_NOTES.md | 아키텍처 결정, 솔루션 옵션 분석 |
| 3 | PRD | PRD.md | User Story, Acceptance Criteria |
| 4 | DDL | DDL.md | 테이블 스키마, Flyway 마이그레이션 |
| 5 | TechSpec | TECH_SPEC.md | API 엔드포인트, Port 인터페이스 |
| 6 | TodoList | TODOLIST.md | PR 단위 작업 분해, 의존성 정리 |
| 7 | Implement | 코드 | ⚠️ **TDD 필수** (🔴→🟢→🔵 반복) |
| 8 | Validate | 검증 리포트 | 6-Layer Validation |
| 9 | PR | Pull Request | 검증 통과 후 생성 |

> ⚠️ **TDD 필수**: Implement는 [tdd-workflow](../tdd-workflow/SKILL.md) 참조. 테스트 먼저 → 구현 → 리팩토링

**반복 구간**: Implement ⇄ Validate (검증 실패 시 수정 후 재검증)

## Arguments

| Argument | Required | Description |
|----------|----------|-------------|
| `feature-name` | Yes | 기능 이름 (예: email-verification) |
| `--domain` | Yes | 도메인 모듈명 (예: user, order) |
| `--from-plan` | No | /plan에서 핸드오프 받은 경우 |
| `--skip-design` | No | 설계 단계 건너뛰기 |
| `--skip-prd` | No | PRD 단계 건너뛰기 |

## Integration with /plan

`/plan` 완료 후 "개발 시작" 선택 시:

| 단계 | 내용 |
|------|------|
| Context 수신 | PLANNING.md, POLICY.md 위치, 요구사항 ID(R-00X), 정책 ID(POL-00X) |
| Discovery | PLANNING.md에서 요구사항, POLICY.md에서 비즈니스 규칙 추출, 개발 범위 확정 |
| 이후 | Design Phase부터 진행 |

## Hexagonal Architecture Alignment

| 산출물 | Hexagonal Layer |
|--------|-----------------|
| DESIGN_NOTES.md | 전체 아키텍처 결정 |
| PRD.md | Domain Model 도출 |
| DDL.md | JPA Entity 설계 |
| TECH_SPEC.md | Port/Adapter 설계 |
| TODOLIST.md | PR 단위 구현 계획 |
| implement | 실제 코드 구현 |
| validate | 아키텍처 규칙 검증 |

## Progress Tracking

`docs/{domain}/{feature}/PROGRESS.yaml`:

```yaml
orchestrator: feature
feature: {feature-name}
domain: {domain}
from_plan: true | false
current_phase: design | prd | ddl | techspec | todolist | implement | validate | pr

phases:
  design: { status: pending | in_progress | completed }
  prd: { status: pending | in_progress | completed }
  ddl: { status: pending | in_progress | completed }
  techspec: { status: pending | in_progress | completed }
  todolist: { status: pending | in_progress | completed }
  implement: { status: pending | in_progress | completed, current_pr: 1 }
  validate: { status: pending | in_progress | completed, layers_passed: [1,2,3,4,5,6] }
  pr: { status: pending | completed, pr_url: null }
```

## ✅ 완료 조건

```bash
# 모든 문서 + 빌드 + 검증
./gradlew check && \
  ls docs/{domain}/{feature}/*.md | wc -l | xargs -I {} sh -c '[ {} -ge 5 ] && echo "✅ FEATURE COMPLETE"'
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| Phase 간 컨텍스트 유실 | 세션 길어짐 | PROGRESS.yaml로 상태 추적 |
| DDL과 Entity 불일치 | 동기화 누락 | DDL 변경 시 Entity 즉시 업데이트 |
| Validation 반복 실패 | 아키텍처 위반 | `/validate` 단독 실행하여 원인 파악 |
| PR 크기 초과 | 분해 부족 | `/todolist`로 재분해 |
| from-plan 누락 | 핸드오프 실패 | PLANNING.md, POLICY.md 수동 확인 |
| 도메인 선택 오류 | 잘못된 --domain | modules/domains/ 확인 |
| 중간 Phase 실패 | 이전 Phase 미완료 | 해당 skill 단독 실행 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/plan` | 선행 오케스트레이터 (기획) |
| `design` | Phase 2: 설계 |
| `prd` | Phase 3: 요구사항 |
| `ddl` | Phase 4: DB 스키마 |
| `techspec` | Phase 5: API 스펙 |
| `todolist` | Phase 6: 작업 분해 |
| `implement` | Phase 7: 코드 구현 (TDD) |
| `validate` | Phase 8: 검증 |
| `tdd-workflow` | TDD 참조 (implement 필수) |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)
