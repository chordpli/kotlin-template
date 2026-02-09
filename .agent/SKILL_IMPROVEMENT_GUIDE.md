# Skill Improvement Guide

이 문서는 `.agent/skills/` 내 skill 파일들을 개선할 때 참고한 원칙, 패턴, 근거를 정리합니다.

---

## 1. 참고 자료

### 1.1 Primary Reference: skill-creator

**위치**: `.agent/skills/skill-creator/SKILL.md`

skill-creator는 skill 작성의 공식 가이드로, 다음 원칙을 정의합니다:

| 원칙 | 내용 | 근거 |
|------|------|------|
| **500줄 제한** | SKILL.md는 최대 500줄 | Claude의 컨텍스트 효율성 |
| **Progressive Disclosure** | metadata → body → references | 필요할 때만 상세 내용 로드 |
| **YAML Frontmatter** | name, description 필수 | 자동 트리거 및 skill 인식 |
| **Trigger 포함** | description에 "Triggers: ..." | 사용자가 skill 호출 방법 인식 |

### 1.2 공식 문서 및 외부 참고자료

| 출처 | URL | 핵심 내용 |
|------|-----|----------|
| **Anthropic Skills Docs** | [code.claude.com/docs/en/skills](https://code.claude.com/docs/en/skills) | 공식 스킬 가이드 |
| **Anthropic Skills Repo** | [github.com/anthropics/skills](https://github.com/anthropics/skills) | 공식 스킬 예시 |
| **Awesome Claude Skills** | [github.com/travisvn/awesome-claude-skills](https://github.com/travisvn/awesome-claude-skills) | 커뮤니티 인기 스킬 모음 |
| **everything-claude-code** | [github.com/affaan-m/everything-claude-code](https://github.com/affaan-m/everything-claude-code) | 종합 Claude Code 설정 |
| **Claude Code Showcase** | [github.com/ChrisWiles/claude-code-showcase](https://github.com/ChrisWiles/claude-code-showcase) | 프로젝트 설정 예시 |

### 1.3 SuperClaude Framework

**위치**: `~/.agent/` (사용자 전역 설정)

SuperClaude의 원칙들이 skill 설계에 영향:

```
PRINCIPLES.md → 코드보다 증거, 효율성 > 장황함
MODES.md → Task Management, Token Efficiency
ORCHESTRATOR.md → Quality Gates, Validation Framework
```

### 1.4 Shalux-Mini 아키텍처

**위치**: `/CLAUDE.md`, `.agent/rules/`

Shalux-Mini의 핵심 패턴이 skill 내용에 반영:

| 패턴 | 내용 | skill 적용 |
|------|------|-----------|
| **Hexagonal Architecture** | Domain ↔ Entity ↔ Service ↔ Handler | implement, validate |
| **sealed class Result** | 에러 처리 (Success, NotFound, etc.) | 모든 Service 코드 패턴 |
| **Service-per-Operation** | `{Verb}{Name}Service` | implement, review |
| **UpdateValue<T>** | PATCH 3-state (NoChange, Set) | techspec, implement |
| **Soft Delete** | `deletedAt IS NULL` 조건 필수 | ddl, implement |
| **DTO 직접 반환** | ResponseEntity 금지 | validate, implement |

**핵심 규칙 (skill 작성 시 반영):**
```kotlin
// ❌ 금지 - ResponseEntity
fun getUser(): ResponseEntity<UserResponse>

// ✅ 허용 - DTO 직접 반환
fun getUser(): UserResponse

// ❌ 금지 - JPA 관계 매핑
@OneToMany(mappedBy = "user")
val orders: List<OrderEntity>

// ✅ 허용 - ID 참조
val departmentId: Long?
```

---

## 2. 인기 스킬의 공통 패턴

### 2.1 인기 스킬 분석 결과

**출처**: Awesome Claude Skills, Anthropic Skills, everything-claude-code

| 인기 스킬 | 특징 | 성공 요인 |
|----------|------|----------|
| **Document Suite** (PDF, DOCX, XLSX) | 실제 파일 조작 | 구체적 유스케이스 |
| **obra/superpowers** | 20+ 개 스킬 모음 | TDD, 디버깅, 협업 패턴 |
| **Trail of Bits Security** | 보안 감사 특화 | 전문 영역 집중 |
| **tdd-workflow** | 테스트 주도 개발 | 반복 가능한 워크플로우 |
| **verification-loop** | 검증 루프 패턴 | 품질 보장 자동화 |

### 2.2 성공하는 스킬의 공통점

```
┌─────────────────────────────────────────────────────────────┐
│              인기 스킬의 5가지 공통 패턴                     │
├─────────────────────────────────────────────────────────────┤
│ 1. 명확한 범위 (Clear Scope)                                │
│    → 범용이 아닌 특정 작업에 집중                          │
│                                                             │
│ 2. Progressive Disclosure                                   │
│    → metadata ~100 tokens, body <5K, resources 필요시만     │
│                                                             │
│ 3. 실행 가능한 컴포넌트                                     │
│    → 문서만이 아닌 scripts/, assets/ 포함                  │
│                                                             │
│ 4. 조합 가능한 설계 (Composable)                            │
│    → 다른 스킬과 함께 사용 가능                            │
│                                                             │
│ 5. 반복되는 프롬프트를 스킬로                               │
│    → "같은 프롬프트를 자주 쓴다면 스킬로 만들어라"         │
└─────────────────────────────────────────────────────────────┘
```

### 2.3 스킬 유형별 성공 패턴

| 유형 | 예시 | 핵심 패턴 |
|------|------|----------|
| **Reference** (지식) | api-conventions, coding-standards | inline context, 자동 로드 |
| **Task** (작업) | deploy, commit, build | 수동 호출, step-by-step |
| **Workflow** (워크플로우) | tdd-workflow, verification-loop | 반복 루프, 검증 포함 |
| **Domain** (도메인) | bigquery, aws, terraform | 전문 지식 + 스크립트 |

---

## 3. Description 작성 베스트 프랙티스

### 3.1 Description의 중요성

> **Description은 스킬의 트리거 메커니즘**
> Claude는 description을 보고 스킬을 언제 로드할지 결정합니다.

### 3.2 효과적인 Description 작성법

```yaml
# ✅ 좋은 예시
---
name: implement
description: "TODOLIST.md 기반 코드 구현. PR 단위로 Entity → Repository → Service → Handler 순서 구현. Triggers: /implement, 구현, 코딩, PR 구현"
---

# ❌ 나쁜 예시
---
name: helper
description: "Helpful utility for coding"  # 모호함
---
```

### 3.3 Description 체크리스트

- [ ] **What**: 스킬이 무엇을 하는지 명확히
- [ ] **When**: 언제 사용해야 하는지 (Use when...)
- [ ] **Keywords**: 사용자가 자연스럽게 말할 키워드 포함
- [ ] **Triggers**: 트리거 키워드 명시 (Triggers: /name, 한글 키워드)
- [ ] **길이**: 200자 이내 권장

### 3.4 한국어 트리거 포함 패턴

```yaml
description: "PRD 작성 스킬. Triggers: /prd, PRD 작성, 요구사항 정의, user story, 기능 명세"
```

---

## 4. references/ 폴더 활용 가이드

### 4.1 언제 references/로 분리하나?

| 기준 | SKILL.md에 유지 | references/로 분리 |
|------|----------------|-------------------|
| **크기** | < 100줄 | ≥ 100줄 |
| **사용 빈도** | 항상 필요 | 가끔 참조 |
| **내용 유형** | 핵심 워크플로우 | 상세 예시, 템플릿 |
| **변경 빈도** | 자주 변경 | 안정적 |

### 4.2 분리 패턴

#### Pattern 1: 고수준 가이드 + 참조 파일

```
skill-name/
├── SKILL.md              # 워크플로우 개요 (필수)
├── references/
│   ├── template.md       # 출력 템플릿
│   ├── patterns.md       # 코드 패턴
│   └── examples.md       # 사용 예시
```

**SKILL.md에서 참조:**
```markdown
## 상세 정보
- **템플릿**: [references/template.md](references/template.md)
- **코드 패턴**: [references/patterns.md](references/patterns.md)
```

#### Pattern 2: 도메인별 분리

```
bigquery-skill/
├── SKILL.md (개요 + 네비게이션)
└── references/
    ├── finance.md (매출, 청구 메트릭)
    ├── sales.md (영업 파이프라인)
    └── product.md (API 사용량)
```

#### Pattern 3: 프레임워크별 분리

```
cloud-deploy/
├── SKILL.md (워크플로우 + 선택 가이드)
└── references/
    ├── aws.md
    ├── gcp.md
    └── azure.md
```

### 4.3 분리 시 주의사항

1. **한 단계 깊이만**: references 안에 또 폴더 만들지 않기
2. **목차 포함**: 100줄 이상 파일은 상단에 목차
3. **중복 금지**: 정보는 한 곳에만 (SKILL.md 또는 references)
4. **명시적 참조**: SKILL.md에서 언제 어떤 파일을 읽어야 하는지 명시

### 4.4 분리 대상 예시

| 분리 대상 | 이유 |
|----------|------|
| 상세 코드 템플릿 | 긴 예시 코드 |
| API 스키마 | 참조 문서 |
| 에러 코드 목록 | 가끔 참조 |
| 체크리스트 상세 | 매번 필요하지 않음 |
| 마이그레이션 가이드 | 특정 상황에서만 |

---

## 5. 적용한 개선 패턴

### 5.1 Output Example 패턴

**원칙**: "사용자는 결과를 먼저 보고 싶어한다"

**구조**:
```markdown
## Quick Start
[간단한 사용법]

## Output Example
[실행 결과 예시]

---
[상세 설명...]
```

**적용 대상**:
- **실행형 Skill** (implement, validate, review): Output Example 필수
- **문서 생성 Skill** (prd, ddl, techspec): 💡 예시 템플릿으로 대체 가능

**근거**:
1. Progressive Disclosure - 결과를 먼저 보여주고 방법은 나중에
2. 인지 부하 감소 - "이게 뭘 하는 skill인지" 즉시 파악
3. 기대값 설정 - 사용자가 원하는 결과인지 빠르게 판단

**예시** (implement - Shalux-Mini):
```
━━━ PR #1: Data Layer (user-profile-image) ━━━━━━━━━━━━━━━━━━

📋 구현 목표:
- UserProfileImageEntity.kt (deletedAt 포함)
- UserProfileImageRepository.kt (deletedAt IS NULL)

🔨 구현 중...

✅ Entity 생성 완료 (deletedAt: Instant? 포함)
✅ Repository 생성 완료 (findByUserIdAndDeletedAtIsNull)

📊 검증 중...
./gradlew clean compileKotlin --warning-mode all
BUILD SUCCESSFUL (0 warnings)

✅ PR #1 구현 완료 → /validate 실행 권장
```

### 5.2 Troubleshooting 표준화

**원칙**: "문제 해결 시간 단축"

**구조**:
```markdown
## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| [증상] | [근본 원인] | [해결 방법] |
```

**Shalux-Mini 공통 트러블슈팅**:

| 문제 | 원인 | 해결 |
|------|------|------|
| SpringDoc 스키마 깨짐 | `ResponseEntity` 반환 | DTO 직접 반환으로 변경 |
| 삭제된 데이터 조회됨 | `deletedAt IS NULL` 누락 | Repository 쿼리 조건 추가 |
| N+1 쿼리 발생 | `@OneToMany` 사용 | ID 참조 + 별도 쿼리로 변경 |
| 컴파일 경고 | 미사용 import, 타입 불일치 | `--warning-mode all`로 확인 |

**적용 기준**:
- 모든 실행형 skill에 필수
- Orchestrator skill (workflow)은 선택적

### 5.3 핸드오프 체크리스트 (Sign-off)

**원칙**: "다음 단계로 넘어가기 전 명시적 확인"

**구조**:
```markdown
## 📤 다음 Skill로 전달

**`/next-skill`에 전달할 정보:**
- [전달 항목 1]
- [전달 항목 2]

### 📋 핸드오프 체크리스트 (Sign-off)

**[카테고리 1] 확인:**
- [ ] [확인 항목]
- [ ] [확인 항목]

**[카테고리 2] 확인:**
- [ ] [확인 항목]

> **💬 Sign-off**: "위 체크리스트 확인 완료, `/next-skill` 진행해주세요"
```

**적용 대상**:
- 기획 → 설계 전환점: planning → prd
- 설계 → 구현 전환점: prd → ddl → techspec → todolist

**근거**:
1. 누락 방지 - 필수 항목 체크
2. 명시적 승인 - 사용자 동의 확보
3. 컨텍스트 전달 - 다음 skill이 필요한 정보 명시

### 5.4 코드 스니펫 패턴 (Shalux-Mini 특화)

**원칙**: "잘못된 예시와 올바른 예시를 함께"

**핵심 패턴들**:

```kotlin
// ━━━ Handler 반환 패턴 ━━━

// ❌ 금지 - ResponseEntity
@GetMapping("/{id}")
fun getUser(@PathVariable id: Long): ResponseEntity<UserResponse> {
    return ResponseEntity.ok(service.execute(id))
}

// ✅ 허용 - DTO 직접 반환
@GetMapping("/{id}")
fun getUser(@PathVariable id: Long): UserResponse {
    return when (val result = getUserService.execute(id)) {
        is GetUserService.Result.Success -> UserResponse.from(result.user)
        is GetUserService.Result.NotFound ->
            throw ResponseStatusException(HttpStatus.NOT_FOUND)
    }
}
```

```kotlin
// ━━━ sealed class Result 패턴 ━━━

// ❌ 잘못된 예시 - Exception throw
fun execute(id: Long): User {
    return userRepository.findById(id)
        ?: throw NotFoundException("User not found")
}

// ✅ 올바른 예시 - sealed class Result
fun execute(id: Long): Result {
    val entity = userRepository.findByIdAndDeletedAtIsNull(id)
        ?: return Result.NotFound(id)
    return Result.Success(User.from(entity))
}

sealed class Result {
    data class Success(val user: User) : Result()
    data class NotFound(val id: Long) : Result()
}
```

```kotlin
// ━━━ Soft Delete 쿼리 패턴 ━━━

// ❌ 잘못된 예시 - deletedAt 조건 누락
@Query("SELECT u FROM UserEntity u WHERE u.id = :id")
fun findById(id: Long): UserEntity?

// ✅ 올바른 예시 - deletedAt IS NULL 포함
@Query("SELECT u FROM UserEntity u WHERE u.id = :id AND u.deletedAt IS NULL")
fun findByIdAndDeletedAtIsNull(id: Long): UserEntity?
```

```kotlin
// ━━━ Entity 관계 패턴 ━━━

// ❌ 금지 - JPA 관계 매핑
@Entity
class UserEntity(
    @OneToMany(mappedBy = "user")
    val orders: List<OrderEntity>
)

// ✅ 허용 - ID 참조
@Entity
class UserEntity(
    @Column(name = "department_id")
    val departmentId: Long?
)
// 별도 쿼리: orderRepository.findByUserId(userId)
```

**적용 대상**:
- validate: 위반 패턴 → 수정 방법
- implement/references/PATTERNS.md: 전체 코드 패턴

### 5.5 Progressive Disclosure 구조

**원칙**: "필요한 만큼만, 필요할 때"

**3단계 구조**:
```
SKILL.md (메인)
├── Quick Start (5줄)
├── Output Example (10-20줄)
├── 핵심 내용 (100-200줄)
├── Troubleshooting (10-20줄)
└── references/ (상세 내용)
    ├── template.md
    ├── patterns.md
    └── examples.md
```

**분리 기준**:
| 위치 | 내용 | 기준 |
|------|------|------|
| SKILL.md | 핵심 워크플로우 | 항상 필요 |
| references/ | 상세 템플릿, 예시 | 필요할 때만 참조 |

**근거**:
1. 300줄 제한 준수
2. 토큰 효율성 - 불필요한 내용 로드 방지
3. 가독성 - 핵심 내용에 집중

---

## 6. YAML Frontmatter 옵션

### 6.1 기본 필드 (필수)

```yaml
---
name: skill-name                    # 소문자, 하이픈, 최대 64자
description: "스킬 설명"             # 트리거 키워드 포함
---
```

### 6.2 고급 필드 (선택)

| 필드 | 용도 | 예시 |
|------|------|------|
| `argument-hint` | 자동완성 힌트 | `[file-path]` |
| `disable-model-invocation` | 수동 호출만 | `true` (deploy 등) |
| `user-invocable` | 사용자 메뉴 숨김 | `false` (백그라운드 스킬) |
| `allowed-tools` | 도구 제한 | `Read, Grep, Glob` |
| `context` | 서브에이전트 실행 | `fork` |
| `agent` | 에이전트 유형 | `Explore`, `Plan` |

### 6.3 호출 제어 매트릭스

| 시나리오 | 설정 | 동작 |
|----------|------|------|
| 자동 로드 참조 | 기본값 | Claude가 필요 시 자동 로드 |
| 수동 워크플로우 | `disable-model-invocation: true` | `/name`으로만 호출 |
| 백그라운드 지식 | `user-invocable: false` | 메뉴 숨김, 자동 로드만 |

---

## 7. Skill 유형별 가이드

### 7.1 실행형 Skill (implement, validate, review)

**필수 섹션**:
1. Quick Start
2. **Output Example** ← 핵심
3. 워크플로우/단계
4. 완료 조건
5. Troubleshooting
6. 관련 Skills

**특징**:
- 결과 중심 (무엇이 만들어지는가)
- 검증 명령어 포함 (`./gradlew clean compileKotlin --warning-mode all`)
- 에러 케이스 커버

### 7.2 문서 생성형 Skill (prd, ddl, techspec)

**필수 섹션**:
1. Quick Start
2. 워크플로우
3. 출력 형식 (💡 예시)
4. **핸드오프 체크리스트** ← 핵심
5. Troubleshooting
6. 관련 Skills

**특징**:
- 템플릿 중심
- 검증 One-liner 포함
- 다음 단계 명시

### 7.3 Orchestrator Skill (workflow, plan, feature)

**필수 섹션**:
1. Quick Start
2. 워크플로우 맵 (시각화)
3. 상황별 진입점
4. 각 단계 요약
5. 관련 Skills

**특징**:
- 전체 흐름 시각화
- 분기 조건 명시
- Troubleshooting 선택적

---

## 8. 개선 체크리스트

### 새 Skill 작성 시

```markdown
- [ ] YAML frontmatter (name, description with Triggers)
- [ ] 500줄 이하
- [ ] Quick Start (5줄 이내)
- [ ] Output Example 또는 💡 예시
- [ ] 워크플로우 시각화 (ASCII 또는 테이블)
- [ ] 완료 조건 (검증 명령어)
- [ ] Troubleshooting (5-7개)
- [ ] 관련 Skills 테이블
- [ ] references/ 분리 (상세 내용)
- [ ] Shalux-Mini 패턴 반영 (sealed class Result, DTO 직접 반환 등)
```

### 기존 Skill 개선 시

```markdown
- [ ] 줄 수 확인 (500줄 초과?)
- [ ] Output Example 있는가?
- [ ] Troubleshooting 있는가?
- [ ] 핸드오프 체크리스트 필요한가?
- [ ] 코드 스니펫 ❌/✅ 형식인가?
- [ ] 상세 내용 references/로 분리 가능한가?
- [ ] Description에 트리거 키워드 있는가?
- [ ] Shalux-Mini 규칙 준수하는가? (ResponseEntity 금지, deletedAt IS NULL 등)
```

---

## 9. 변경 이력

| 날짜 | 작업 | 영향 파일 |
|------|------|----------|
| 2025-01-26 | Shalux-Mini 적용 초기 생성 | SKILL_IMPROVEMENT_GUIDE.md |
| 2025-01-26 | Shalux-Mini 패턴 추가 | 섹션 1.4, 5.2, 5.4 |
| 2025-01-26 | 코드 스니펫 Shalux-Mini 특화 | sealed class Result, DTO 반환 |

---

## 10. 참고 문헌

### 내부 문서
- `.agent/skills/skill-creator/SKILL.md` - Skill 작성 공식 가이드
- `.agent/rules/architecture.md` - Shalux-Mini 아키텍처 규칙
- `.agent/rules/security.md` - 보안 규칙 (Soft Delete 등)
- `.agent/rules/codestyle.md` - 코드 스타일 규칙
- `/CLAUDE.md` - 프로젝트 개요 및 핵심 규칙
- `~/.agent/PRINCIPLES.md` - SuperClaude 원칙
- `~/.agent/MODES.md` - 운영 모드

### 외부 문서
- [Anthropic Skills Documentation](https://code.claude.com/docs/en/skills) - 공식 가이드
- [Anthropic Skills Repository](https://github.com/anthropics/skills) - 공식 예시
- [Awesome Claude Skills](https://github.com/travisvn/awesome-claude-skills) - 커뮤니티 모음
- [everything-claude-code](https://github.com/affaan-m/everything-claude-code) - 종합 설정
- [Claude Code Showcase](https://github.com/ChrisWiles/claude-code-showcase) - 프로젝트 예시

### 설계 원칙
- **Progressive Disclosure**: 정보를 단계적으로 공개하여 인지 부하 감소
- **Fail Fast**: 문제를 빨리 발견하고 명확하게 보고
- **Evidence-based**: 모든 결정에 검증 가능한 근거 제시

### UX 원칙
- **Don't Make Me Think**: 사용자가 고민 없이 사용할 수 있어야 함
- **Show, Don't Tell**: 설명보다 예시가 효과적
- **Explicit > Implicit**: 암묵적 가정보다 명시적 확인

### Shalux-Mini 핵심 원칙
- **sealed class Result**: Exception 대신 타입 안전한 결과 반환
- **DTO 직접 반환**: ResponseEntity 금지로 SpringDoc 호환성 보장
- **Soft Delete**: `deletedAt IS NULL` 조건 필수
- **ID 참조**: JPA 관계 매핑 금지, 명시적 쿼리 선호

---

> **이 문서 자체도 개선 대상입니다.**
> 새로운 패턴이나 원칙을 발견하면 업데이트해주세요.
