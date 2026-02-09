---
name: planning
description: "Collaborative requirements discovery for vague ideas. Use BEFORE /design when requirements are unclear. Triggers: 기획해줘, 요구사항 정리, 뭘 만들어야 할지 모르겠어, 아이디어 구체화"
---

# Planning Skill (요구사항 발견)

모호한 아이디어에서 **요구사항을 발견**합니다.

> ⚠️ **PRD와 다름**: Planning은 "발견", PRD는 "문서화"

**Core principle:** Questions before answers.

## 📌 작성자 / 독자

| 구분 | 내용 |
|------|------|
| **작성자** | 기획자 / PM / 개발자 |
| **주요 독자** | 전체 (경영진, 개발팀, 디자인팀) |
| **목적** | "왜 만드나?" - 요구사항 발견 및 합의 |

## Quick Start

```bash
# 1. 모호한 요청 접수
"사용자 활성화 기능 만들어줘" (← 이게 전부?)

# 2. 발견 질문으로 요구사항 도출
# 3. PLANNING.md 작성
# 4. /design으로 전달
```

## 📥 이전 Skill에서 받을 정보

**시작점** - 이전 skill 없음 (워크플로우 최초 진입점)

## 언제 사용하나요?

| 상황 | 이 skill? | 대안 |
|------|----------|------|
| 요구사항이 모호함 | ✅ | - |
| "뭘 만들어야 할지..." | ✅ | - |
| 아이디어만 있음 | ✅ | - |
| 요구사항이 명확함 | ❌ | `/design` 바로 |
| User Story 작성 | ❌ | `/prd` |

## Discovery Questions Framework

### WHO (사용자)
- 주요 사용자는 누구인가?
- 사용자의 기술 수준은?

### WHAT (기능)
- 핵심 기능은 무엇인가?
- MVP 범위는?

### WHY (목표)
- 비즈니스 목표는?
- 성공 지표(KPI)는?

### HOW (제약)
- 기술적 제약은?
- 일정/예산 제약은?

### EDGE (예외)
- 실패 시나리오는?
- 동시성 이슈는?

## Red Flags → 즉시 질문

| 신호 | 의미 | 질문 |
|------|------|------|
| "간단하게" | 범위 불명확 | MVP 범위가 정확히 뭔가요? |
| "나중에" | 우선순위 불명확 | Phase 1에 꼭 필요한가요? |
| "당연히" | 숨겨진 가정 | 구체적으로 어떤 동작인가요? |
| "등등" | 누락된 요구사항 | 전체 목록을 정리해볼까요? |

## PLANNING.md 템플릿

```markdown
# [기능명] 기획 PRD

## 1. 배경
- **문제**: [해결하려는 문제]
- **목표**: [측정 가능한 성공 지표]
- **대상 도메인**: user / order / payment 등

## 2. 사용자 정의
- **주요 사용자**: [누구]
- **사용 시나리오**: [언제, 어떻게]

## 3. 핵심 요구사항
| ID | 요구사항 | 우선순위 | 확정여부 |
|----|---------|---------|---------|
| R-001 | [요구사항] | P0 | ✅ |
| R-002 | [요구사항] | P1 | ✅ |

## 4. 범위
### In-Scope (Phase 1)
- [x] 기능 1
- [x] 기능 2

### Out-of-Scope (Phase 2+)
- [ ] 향후 기능

## 5. 미결 사항
- [ ] [확인 필요한 사항]

## 6. 다음 단계
→ `/design`으로 설계 진행
```

## ✅ 완료 조건 (모두 통과해야 함)

```bash
# 1. 필수 파일 존재 확인
test -f docs/{domain}/{feature}/PLANNING.md && echo "✅ PLANNING.md exists"

# 2. 필수 섹션 포함 확인
grep -q "배경\|Background" docs/{domain}/{feature}/PLANNING.md && \
grep -q "요구사항\|Requirements" docs/{domain}/{feature}/PLANNING.md && \
grep -q "범위\|Scope" docs/{domain}/{feature}/PLANNING.md && \
echo "✅ Required sections exist"

# 3. 미결 사항 없음 확인 (선택)
! grep -q "\- \[ \]" docs/{domain}/{feature}/PLANNING.md && \
echo "✅ No open items" || echo "⚠️ Open items remain"
```

**검증 One-liner:**
```bash
test -f docs/{domain}/{feature}/PLANNING.md && grep -q "R-00" docs/{domain}/{feature}/PLANNING.md && echo "✅ READY FOR /design"
```

## 📋 Handoff Sign-off

다음 skill로 진행하기 전 체크:

- [ ] `PLANNING.md` 생성 완료
- [ ] 요구사항 ID (R-00X) 부여 완료
- [ ] 우선순위 (P0/P1/P2) 설정
- [ ] Scope (In-Scope / Out-of-Scope) 명확히 구분
- [ ] 미결 사항 모두 해결 또는 명시적 보류
- [ ] Discovery Questions (WHO/WHAT/WHY/HOW/EDGE) 답변 확보
- [ ] **Review**: 이해관계자 합의 확인

## 📤 다음 Skill로 전달

**`/design`에 전달할 정보:**
- `docs/{domain}/{feature}/PLANNING.md` 위치
- 핵심 요구사항 목록 (R-001, R-002, ...)
- 범위 (In-Scope / Out-of-Scope)
- 대상 도메인

## 💡 예시: 이메일 인증 기능

**요청**: "이메일 인증 기능 만들어줘"

**발견 질문**:
1. 회원가입 시 인증인가요, 비밀번호 찾기 시인가요?
2. 인증 코드 유효 기간은? (5분? 30분?)
3. 재발송 제한이 있나요? (1분 간격? 하루 10회?)
4. 인증 실패 시 계정 잠금 정책은?

**결과 PLANNING.md**:
```markdown
# 이메일 인증 기획 PRD

## 1. 배경
- **문제**: 유효하지 않은 이메일로 가입하는 사용자 발생
- **목표**: 가입 후 24시간 내 인증 완료율 95%
- **대상 도메인**: user

## 2. 사용자 정의
- **주요 사용자**: 신규 가입자
- **사용 시나리오**: 회원가입 직후 이메일 인증

## 3. 핵심 요구사항
| ID | 요구사항 | 우선순위 | 확정여부 |
|----|---------|---------|---------|
| R-001 | 6자리 인증 코드 이메일 발송 | P0 | ✅ |
| R-002 | 인증 코드 5분 유효 | P0 | ✅ |
| R-003 | 재발송 1분 간격 제한 | P1 | ✅ |

## 4. 범위
### In-Scope
- [x] 인증 코드 생성 및 발송
- [x] 인증 코드 검증

### Out-of-Scope
- [ ] 비밀번호 찾기 인증 (Phase 2)

## 5. 미결 사항
- (없음)

## 6. 다음 단계
→ `/design`으로 설계 진행
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| 요구사항이 계속 바뀜 | 범위 미확정 | In/Out Scope 먼저 확정, Phase 구분 |
| 사용자가 답을 모름 | 질문이 너무 추상적 | 구체적 예시로 질문, A/B 선택지 제시 |
| 기술적 질문 | planning 범위 아님 | /design으로 위임, 기술 결정 보류 |
| 우선순위 혼란 | P0/P1/P2 기준 불명확 | MVP 기준 정의, 비즈니스 임팩트로 분류 |
| 이해관계자 누락 | 사용자 분석 미흡 | WHO 질문 재검토, 페르소나 정의 |
| Red Flag 무시 | "간단하게", "당연히" 등 | 즉시 명확화 질문, 숨겨진 가정 도출 |
| 미결 사항 과다 | 정보 수집 부족 | 핵심 항목 우선 확정, 나머지 Phase 2로 이동 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/design` | 다음 단계: 설계 고민 |
| `/prd` | 개발용 PRD (User Story) |
| `/workflow` | 전체 흐름 확인 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)

## 다음 단계

PLANNING 완료 후 → `/design`으로 설계 진행
