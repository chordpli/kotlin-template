# .claude Configuration

Kotlin/Spring Boot 헥사고날 아키텍처 템플릿을 위한 Claude Code 설정.

> **Reference**: [everything-claude-code](https://github.com/affaan-m/everything-claude-code) + oceanlife-server 패턴 기반

## 🚀 Quick Start: Two Orchestrators

### 기획부터 시작 (요구사항 불명확)

```bash
/plan email-verification --domain user
# → PLANNING.md, POLICY.md 생성
# → "개발 시작하시겠습니까?" → Yes: /feature 자동 연결
```

### 개발부터 시작 (요구사항 명확)

```bash
/feature email-verification --domain user
# → Discovery → Design → PRD → DDL → TechSpec → TodoList → Implement → PR
```

### 자연어로 요청

```bash
"기획해줘"       # → /plan 실행
"개발해줘"       # → /feature 실행
"설계해줘"       # → design skill 실행
"정책 수립해줘"  # → policy skill 실행
```

## Directory Structure

```
.claude/
├── README.md                    # 이 파일
├── settings.local.json          # 프로젝트 설정
│
├── skills/                      # 워크플로우 스킬 (YAML frontmatter)
│   ├── SKILLS.md               # ★ 스킬 마스터 인덱스
│   │
│   │  # /plan 오케스트레이터 영역
│   ├── plan/SKILL.md           # ★ /plan 오케스트레이터
│   ├── planning/SKILL.md       # 요구사항 발견
│   ├── policy/SKILL.md         # 비즈니스 정책 수립 (NEW)
│   │
│   │  # /feature 오케스트레이터 영역
│   ├── design/SKILL.md         # 설계 고민
│   ├── prd/SKILL.md            # 요구사항 정의
│   ├── ddl/SKILL.md            # DB 스키마
│   ├── techspec/SKILL.md       # 기술 스펙
│   ├── todolist/SKILL.md       # 작업 분해
│   ├── implement/SKILL.md      # 코드 구현
│   ├── validate/SKILL.md       # 6-Layer 검증
│   │
│   │  # 참조 스킬
│   ├── kotlin-patterns/SKILL.md    # [참조] Kotlin 패턴
│   ├── hexagonal-patterns/SKILL.md # [참조] 헥사고날 패턴
│   └── tdd-workflow/SKILL.md       # [참조] TDD 워크플로우
│
├── commands/                    # 슬래시 커맨드
│   ├── plan.md                 # ★ /plan 오케스트레이터 (NEW)
│   ├── feature.md              # ★ /feature 오케스트레이터
│   ├── tdd.md                  # /tdd 워크플로우
│   ├── arch-review.md          # /arch-review 검토
│   └── domain-create.md        # /domain-create 생성
│
├── agents/                      # 전문 에이전트 정의
│   ├── tdd-guide.md            # TDD 전문가
│   ├── architect.md            # 헥사고날 아키텍처 전문가
│   ├── code-reviewer.md        # 코드 리뷰 전문가
│   └── build-resolver.md       # 빌드 오류 해결 전문가
│
├── rules/                       # 항상 적용되는 규칙
│   ├── architecture.md         # 헥사고날 아키텍처 규칙
│   ├── security.md             # OWASP Top 10 보안 규칙
│   ├── codestyle.md            # Kotlin 코드 스타일
│   └── testing.md              # 테스팅 규칙
│
└── hooks/                       # 자동화 훅
    └── README.md               # 훅 설정 가이드
```

## Two Orchestrators Architecture

```
┌──────────────────────────────────────┐     ┌────────────────────────────────────────────────────────────────────┐
│              /plan                    │     │                           /feature                                 │
│           (기획 영역)                 │     │                          (개발 영역)                               │
│                                       │     │                                                                    │
│  ┌──────────┐   ┌──────────┐         │     │  ┌────────┐   ┌───────┐   ┌──────┐   ┌──────────┐   ┌──────────┐  │
│  │ planning │ → │  policy  │  ──────────→  │  │ design │ → │  prd  │ → │ ddl  │ → │ techspec │ → │ todolist │  │
│  │(요구사항)│   │(정책,선택)│         │     │  │(설계)  │   │(요구) │   │(DB)  │   │(API)     │   │(분할)    │  │
│  └──────────┘   └──────────┘         │     │  └────────┘   └───────┘   └──────┘   └──────────┘   └──────────┘  │
│                                       │     │                                                            ↓      │
│  PLANNING.md    POLICY.md            │     │                                                     ┌────────────┐ │
│                                       │     │                                                 ┌──▶│ implement  │ │
└──────────────────────────────────────┘     │                                                 │   └────────────┘ │
                                              │                                          수정   │          ↓      │
                                              │                                          필요   │   ┌────────────┐ │
                                              │                                                 └───│  validate  │ │
                                              │                                                     └────────────┘ │
                                              │                                                            ↓      │
                                              │                                                     ┌────────────┐ │
                                              │                                                     │  PR 생성   │ │
                                              │                                                     └────────────┘ │
                                              └────────────────────────────────────────────────────────────────────┘
```

## 상황별 진입점

| 상황 | 시작 명령 | 이유 |
|------|----------|------|
| **새 기능 (기획부터)** | `/plan` | 요구사항 발견 + 정책 수립 → /feature 연결 |
| **요구사항 명확, 개발만** | `/feature` | 설계 → 구현 바로 진행 |
| **기획만 필요** | `/plan` | 기획 문서만 생성 |
| 설계 고민만 | `design 해줘` | DESIGN_NOTES.md 생성 |
| API 설계만 | `techspec 작성해줘` | TECH_SPEC.md 생성 |
| 바로 구현 | `implement 해줘` | 코드 작성 |

## Commands Quick Reference

| Command | Usage | Description |
|---------|-------|-------------|
| `/plan` | `/plan {name} --domain {domain}` | 기획 오케스트레이터 (NEW) |
| `/feature` | `/feature {name} --domain {domain}` | 개발 오케스트레이터 |
| `/tdd` | `/tdd "feature desc"` | TDD 워크플로우 시작 |
| `/arch-review` | `/arch-review --domain user` | 아키텍처 검토 |
| `/domain-create` | `/domain-create order` | 새 도메인 모듈 생성 |

## Agents

| Agent | Purpose | Activation |
|-------|---------|------------|
| `tdd-guide` | TDD 워크플로우 강제 | 기능 구현, 버그 수정 |
| `architect` | 헥사고날 아키텍처 검증 | 새 모듈, 설계 논의 |
| `code-reviewer` | 코드 품질/보안 검토 | PR 리뷰, 코드 리뷰 |
| `build-resolver` | Gradle 빌드 오류 해결 | 빌드 실패 |

## Rules (항상 적용)

| Rule | Enforces |
|------|----------|
| `architecture` | 도메인 순수성, 의존성 방향, Port 패턴, ID/에러 처리 |
| `security` | OWASP Top 10, 하드코딩 금지, SQL Injection 방지 |
| `codestyle` | val 우선, null safety, SingleValueObject 패턴 |
| `testing` | 커버리지 80%+, Given-When-Then, Result 검증 |

## Key Principles

### 1. Domain Purity (도메인 순수성)

```kotlin
// ❌ FORBIDDEN in domain layer
@Entity, @Service, @Component
import org.springframework.*

// ✅ Domain is pure Kotlin
class User(val id: UserId, val email: Email)
```

### 2. Dependency Direction (의존성 방향)

```
Domain → (nothing)
Application → Domain
Adapter → Application, Domain
```

### 3. Port/Adapter Pattern

```kotlin
// Input Port
interface CreateUserUseCase : UseCase<CreateUserCommand, Result<User, UserError>>

// Output Port
interface UserRepositoryPort : Repository<User, UserId>

// Adapter
class UserRepositoryAdapter(...) : UserRepositoryPort
```

### 4. TSID Over UUID

```kotlin
// ✅ CORRECT
val id = UserId(TsidGenerator.generate())

// ❌ WRONG
val id = UUID.randomUUID()
```

### 5. Result Over Exceptions

```kotlin
// ✅ CORRECT
fun createUser(...): Result<User, UserError>

// ❌ WRONG
fun createUser(...): User { throw Exception() }
```

## 6-Layer Validation (/validate)

```bash
# 전체 검증
./gradlew check

# 레이어별 검증
Layer 1: Build        → ./gradlew compileKotlin --warning-mode all
Layer 2: Architecture → ./gradlew test --tests "*ArchitectureTest*"
Layer 3: Module Pattern → grep 검증 (@ManyToOne, ResponseEntity 등)
Layer 4: Code Quality  → ./gradlew ktlintCheck
Layer 5: Test Coverage → ./gradlew test + jacocoTestReport
Layer 6: PR Readiness  → ./gradlew build
```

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

## Integration with SuperClaude

이 설정은 `~/.claude/`의 SuperClaude 프레임워크와 함께 동작합니다:

- **COMMANDS.md**: 글로벌 커맨드 정의
- **PERSONAS.md**: 전문가 페르소나 정의
- **RULES.md**: 글로벌 규칙

프로젝트 `.claude/` 설정이 글로벌 설정을 오버라이드합니다.

## Usage Examples

### 새 기능 (기획부터)

```bash
/plan email-verification --domain user

# 1. planning  → PLANNING.md (요구사항 발견)
# 2. policy    → POLICY.md (비즈니스 정책, 선택)
# 3. handoff   → "개발 시작하시겠습니까?"
#    → Yes: /feature 자동 연결
```

### 새 기능 (개발부터)

```bash
/feature email-verification --domain user

# 1. discovery → 요구사항 확인 (from-plan이면 PLANNING.md 참조)
# 2. design    → DESIGN_NOTES.md
# 3. prd       → PRD.md
# 4. ddl       → DDL.md
# 5. techspec  → TECH_SPEC.md
# 6. todolist  → TODOLIST.md
# 7. implement ⇄ validate (반복)
# 8. PR 생성
```

### TDD 워크플로우

```bash
/tdd "Create user activation feature"
→ Agent: tdd-guide 활성화
→ Skill: tdd-workflow 적용
→ Rule: testing-rules 적용
```

### Architecture Review

```bash
/arch-review --domain user
→ Agent: architect 활성화
→ Skill: hexagonal-patterns 적용
→ Rule: hexagonal-rules 검증
```

## Maintenance

### Adding New Skill

1. `skills/{skill-name}/` 디렉토리 생성
2. `SKILL.md` 파일 작성 (YAML frontmatter 포함)
3. `skills/SKILLS.md` 인덱스 업데이트

### YAML Frontmatter Format

```yaml
---
name: skill-name
description: "Skill description for auto-activation"
metadata:
  version: "1.0.0"
  output: docs/{domain}/{feature}/OUTPUT.md
  parent: orchestrator-name  # NEW: 소속 오케스트레이터
  stage: 1                   # NEW: 오케스트레이터 내 순서
allowed-tools:
  - Read
  - Write
  - Glob
compatibility:
  previous: previous-skill
  next: next-skill
---
```

## Credits

- Pattern Reference: [everything-claude-code](https://github.com/affaan-m/everything-claude-code)
- Advanced Patterns: oceanlife-server/.claude
- Architecture: Hexagonal (Ports and Adapters)
- Framework: Kotlin + Spring Boot
