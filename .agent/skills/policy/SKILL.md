---
name: policy
description: "Use when defining business rules and policies for domain features. Creates POLICY.md with CAVEV model (Condition, Action, Value, Exception, Validation). Triggers: 비즈니스 규칙, 정책 정의, policy, 운영 정책"
---

# Policy Skill

비즈니스 규칙과 운영 정책을 명확히 정의합니다.

**Core principle:** Rules before implementation.

## Purpose

PLANNING.md의 요구사항을 기반으로 구체적인 비즈니스 로직을 규정합니다.

## Quick Start

```bash
/policy email-verification --domain user

# PLANNING.md 기반 자동 분석
/policy email-verification --domain user --from-planning
```

## Output Example

```
━━━ /policy email-verification --domain user ━━━━━━━━━━━━━━━━━━━

📋 Policy Discovery
   🔍 PLANNING.md 분석 중...
   → R-001: 이메일 인증 요청
   → R-002: 인증 코드 검증
   → R-003: 재발송 제한

📋 Business Rules 정의
   ✅ POL-001: 인증 토큰 유효 시간 (P1)
      Condition: 이메일 인증 요청 시
      Value: 24시간 유효, 5분 재발송 간격

   ✅ POL-002: 일일 발송 제한 (P1)
      Condition: 인증 이메일 발송 시
      Value: 일일 최대 5회

   ✅ POL-003: VIP 예외 정책 (P2)
      Condition: VIP 사용자 인증 요청 시
      Exception: 재발송 간격 1분

   ✅ POL-004: 인증 실패 처리 (P1)
      Error: TOKEN_EXPIRED, RATE_LIMITED, DAILY_LIMIT_EXCEEDED

📋 Output
   ✅ POLICY.md 생성 완료
   → docs/user/email-verification/POLICY.md
   → 정책 4개, P1: 3개, P2: 1개

✅ /policy 완료!
```

## When to Use

```yaml
Use Policy Skill:
  - 복잡한 비즈니스 규칙이 있을 때
  - 여러 조건에 따른 다른 처리가 필요할 때
  - Edge Case 처리가 중요할 때
  - 정책이 자주 변경될 수 있을 때

Skip Policy Skill:
  - 단순 CRUD 기능
  - 비즈니스 규칙이 명확하고 단순할 때
  - 기술적 구현만 필요할 때
```

## Workflow

| Step | Input | Activity | Output |
|------|-------|----------|--------|
| 1 | `PLANNING.md` | 요구사항 분석 | 비즈니스 규칙 후보 |
| 2 | 비즈니스 규칙 | Policy Discovery: 규칙 식별, 조건/행동 정의, 우선순위 설정, Edge Case 처리 | 정책 정의 |
| 3 | 정책 정의 | 문서화 | `POLICY.md` |

> **Flow**: `PLANNING.md` → Policy Discovery → `POLICY.md`

## Business Rule Framework

### CAVEV Model

```yaml
C - Condition (조건):
    규칙이 적용되는 상황을 명확히 정의

A - Action (행동):
    조건 충족 시 수행할 동작

V - Value (값):
    적용할 구체적인 값이나 계산식

E - Exception (예외):
    규칙의 예외 상황

V - Validation (검증):
    규칙 적용 후 검증 방법
```

### Example

```yaml
POL-001: 이메일 인증 유효 시간
  Condition: 사용자가 이메일 인증을 요청할 때
  Action: 인증 토큰 발급 및 이메일 발송
  Value:
    - 토큰 유효시간: 24시간
    - 재발송 제한: 5분 간격
    - 일일 최대: 5회
  Exception:
    - VIP 사용자: 재발송 제한 1분
    - 관리자 요청: 제한 없음
  Validation:
    - 토큰 만료 시 "TOKEN_EXPIRED" 에러
    - 재발송 제한 시 "RATE_LIMITED" 에러
```

## Policy Document Structure

### POLICY.md Template

```markdown
# {Feature} Policy

## Meta
| Key | Value |
|-----|-------|
| Feature | {feature-name} |
| Domain | {domain} |
| Version | 1.0.0 |
| Status | Draft / Review / Approved |
| Related Planning | R-001, R-002, R-003 |

## Business Rules

### POL-001: {Rule Name}

**Priority**: P1 (필수) | P2 (중요) | P3 (권장)

**Condition (조건)**
```
{rule이 적용되는 조건}
```

**Action (행동)**
```
{조건 충족 시 수행할 행동}
```

**Value (값)**
| Parameter | Value | Unit | Note |
|-----------|-------|------|------|
| {param} | {value} | {unit} | {note} |

**Exception (예외)**
| Case | Handling | Reason |
|------|----------|--------|
| {case} | {handling} | {reason} |

**Validation (검증)**
- [ ] {검증 항목 1}
- [ ] {검증 항목 2}

---

### POL-002: {Another Rule}
...

## Policy Matrix

| ID | Condition | Action | Priority | Mapping |
|----|-----------|--------|----------|---------|
| POL-001 | {condition} | {action} | P1 | R-001 |
| POL-002 | {condition} | {action} | P2 | R-002 |

## Error Policy

| Error Code | Condition | Response | HTTP Status |
|------------|-----------|----------|-------------|
| {code} | {when} | {message} | {status} |

## Change Log

| Version | Date | Changes | Author |
|---------|------|---------|--------|
| 1.0.0 | {date} | Initial policy | {author} |
```

## Domain Mapping

### Policy → Domain Code

```kotlin
// POLICY.md POL-001 → Domain Service
class EmailVerificationService(
    private val config: EmailVerificationConfig  // Value에서 추출
) {
    fun requestVerification(email: Email): Result<VerificationToken, VerificationError> {
        // Condition 검증
        if (isRateLimited(email)) {
            return Result.failure(VerificationError.RateLimited)
        }

        // Action 수행
        val token = generateToken(
            validityPeriod = config.tokenValidityHours  // Value
        )

        // Exception 처리
        if (isVipUser(email)) {
            applyVipPolicy(token)
        }

        return Result.success(token)
    }
}

// Value → Configuration
data class EmailVerificationConfig(
    val tokenValidityHours: Int = 24,
    val resendIntervalMinutes: Int = 5,
    val dailyMaxAttempts: Int = 5
)

// Error Policy → Sealed Error
sealed interface VerificationError : DomainError {
    data object TokenExpired : VerificationError
    data object RateLimited : VerificationError
    data object DailyLimitExceeded : VerificationError
}
```

### Policy → Validation Rules

```kotlin
// POLICY.md Validation → Value Object
@JvmInline
value class Email private constructor(val value: String) {
    companion object {
        fun create(value: String): Result<Email, EmailError> {
            // Validation rules from POLICY.md
            return when {
                value.isBlank() -> Result.failure(EmailError.Empty)
                !value.matches(EMAIL_REGEX) -> Result.failure(EmailError.InvalidFormat)
                value.length > MAX_LENGTH -> Result.failure(EmailError.TooLong)
                else -> Result.success(Email(value))
            }
        }
    }
}
```

## Priority Guidelines

### P1 - 필수 (Critical)

```yaml
정의: 시스템 동작에 필수적인 규칙
예시:
  - 인증/인가 규칙
  - 데이터 무결성 규칙
  - 보안 관련 정책
적용: 반드시 구현, 예외 불가
```

### P2 - 중요 (Important)

```yaml
정의: 비즈니스에 중요하지만 예외 가능
예시:
  - 비즈니스 로직 규칙
  - 사용자 경험 관련 정책
  - 성능 요구사항
적용: 구현 필수, 특수 상황 예외 가능
```

### P3 - 권장 (Recommended)

```yaml
정의: 있으면 좋지만 필수는 아님
예시:
  - UI/UX 개선 사항
  - 최적화 정책
  - 편의 기능
적용: 시간 여유 시 구현
```

## Validation Checklist

```yaml
Before Completing:
  - [ ] 모든 정책에 고유 ID (POL-00X) 부여
  - [ ] 각 정책에 우선순위 설정
  - [ ] PLANNING.md 요구사항과 매핑 완료
  - [ ] Edge Case 정의
  - [ ] Error Policy 정의
  - [ ] 기술 검토 완료

Quality Check:
  - [ ] 정책 간 충돌 없음
  - [ ] 구현 가능한 수준으로 구체화
  - [ ] 테스트 가능한 조건 명시
```

## ✅ 완료 조건

```bash
# 1. POLICY.md 생성 확인
test -f docs/{domain}/{feature}/POLICY.md && echo "✅ POLICY.md exists"

# 2. 정책 ID 부여 확인
grep -c "POL-[0-9]\{3\}" docs/{domain}/{feature}/POLICY.md

# 3. 우선순위 설정 확인
grep -E "(P1|P2|P3)" docs/{domain}/{feature}/POLICY.md

# 4. PLANNING.md 매핑 확인
grep -c "R-[0-9]\{3\}" docs/{domain}/{feature}/POLICY.md
```

**검증 One-liner:**
```bash
test -f docs/{domain}/{feature}/POLICY.md && grep -q "POL-001" docs/{domain}/{feature}/POLICY.md && echo "✅ POLICY COMPLETE"
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| 정책이 너무 추상적 | CAVEV 모델 미적용 | Condition/Action/Value/Exception/Validation 구체화 |
| 정책 간 충돌 | 우선순위 미설정 | P1/P2/P3 재검토, Policy Matrix로 충돌 식별 |
| PLANNING.md 매핑 누락 | 요구사항 분석 부족 | Related Planning 컬럼 추가, R-00X와 POL-00X 매핑 |
| 예외 케이스 처리 미흡 | Exception 분석 부족 | Edge Case 시나리오 워크숍, Error Policy 보완 |
| 검증 불가능한 정책 | Validation 조건 모호 | 테스트 가능한 조건으로 재작성, 구체적 수치 명시 |
| 기술적 구현 불가 | 아키텍처 검토 누락 | `/design`과 연계, 기술 제약 사항 반영 |
| 정책 변경 이력 유실 | Change Log 미관리 | Version/Date/Changes/Author 기록 필수 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/planning` | 선행 - 요구사항 제공 |
| `/feature` | 후행 - 정책 기반 개발 |
| `/design` | 정책을 아키텍처에 반영 |
| `/techspec` | 정책을 API에 반영 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)
