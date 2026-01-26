---
description: AI assistant guidance for Kotlin Hexagonal Architecture Template
globs: []
alwaysApply: true
priority: 1
---

# AGENTS.md

AI assistant guidance for this Kotlin/Spring Boot Hexagonal Architecture template.

> **Quick Start**: [docs/QUICK_START.md](./docs/QUICK_START.md) | **Architecture**: [docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md)

## AI File Structure

This project is configured so that various AI code assistants can use consistent guidelines:

- **agents.md** (this file): The unified guide source for all AI assistants
- **Symbolic links** (all pointing to agents.md):
  - `claude.md` → For Claude AI
  - `gemini.md` → For Google Gemini
  - `.clinerules` → For Cline
  - `.cursor/rules/general-instructions.mdc` → For Cursor
  - `.github/copilot-instructions.md` → For GitHub Copilot

**Important**: Modifying only the agents.md file will automatically reflect changes across all AI tools.

---

## Mandatory Guidelines

- **🚨 CRITICAL: ALWAYS create or update AGENTS.md files when working with modules** - See "AGENTS.md Creation and Update Rules" section below. THIS IS MANDATORY.
- Follow existing code patterns and conventions in `modules/domains/user/` (reference implementation)
- Use `make format` before committing (ktlint)
- **📝 Documentation Tone**: Korean docs use polite ~요/~해요 style ("이 기능을 사용해요")

---

## Rule Priority (Highest → Lowest)

1. **Security**: Never introduce vulnerabilities (OWASP Top 10)
2. **Architecture**: Hexagonal layer boundaries are inviolable
3. **Domain Purity**: `modules/core` and domain models must remain Spring/JPA-free
4. **Existing Patterns**: Follow patterns in `modules/domains/user/` (reference implementation)
5. **Code Style**: ktlint rules (`make format`)

---

## Tech Stack

```yaml
Core:
  Language: Kotlin 2.3.0
  Framework: Spring Boot 3.5.6
  JDK: Java 24
  Build: Gradle 9.x (Kotlin DSL)
  Package: com.template

Applications:
  Service API: localhost:8080
  Admin Portal: localhost:8081

Infrastructure:
  Database: PostgreSQL 15 (H2 for local)
  Cache: Redis 7
  Messaging: Kafka 7.6

Standards:
  IDs: TSID (64-bit, time-sorted)
  Events: CloudEvents 1.0
  Errors: RFC 7807 Problem Details
  Pagination: Cursor-based
```

---

## Module-Specific Guidelines

**Important: For detailed guidelines for each module, refer to the AGENTS.md file in that directory.**

### Main Module AGENTS.md File Locations

| Module | Path | Description |
|--------|------|-------------|
| **User Domain** | [`modules/domains/user/AGENTS.md`](modules/domains/user/AGENTS.md) | **Reference implementation** - Copy this for new domains |
| **Core** | [`modules/core/AGENTS.md`](modules/core/AGENTS.md) | Hexagonal abstractions (Spring-free!) |
| **Common** | [`modules/common/AGENTS.md`](modules/common/AGENTS.md) | TSID, Result, Pagination utilities |

### Planned AGENTS.md (Create when working on these)

| Module | Path | Description |
|--------|------|-------------|
| Infrastructure | `modules/infrastructure/AGENTS.md` | Event publishing, Outbox, Saga |
| Infrastructure-Kafka | `modules/infrastructure-kafka/AGENTS.md` | Kafka adapters |
| Infrastructure-Redis | `modules/infrastructure-redis/AGENTS.md` | Redis adapters |
| Test Fixtures | `modules/test-fixtures/AGENTS.md` | TestContainers, test utilities |
| Service App | `apps/service/AGENTS.md` | REST API endpoints |
| Admin App | `apps/admin/AGENTS.md` | Admin Portal endpoints |

### When to Refer to Which AGENTS.md

| Task | Refer to |
|------|----------|
| Creating new domain module | [`modules/domains/user/AGENTS.md`](modules/domains/user/AGENTS.md) |
| Adding UseCase/Command/Query | [`modules/core/AGENTS.md`](modules/core/AGENTS.md) |
| Working with TSID/Result/Pagination | [`modules/common/AGENTS.md`](modules/common/AGENTS.md) |
| Adding Value Object | [`modules/domains/user/AGENTS.md`](modules/domains/user/AGENTS.md) (see vo/ section) |
| Adding Domain Event | [`modules/domains/user/AGENTS.md`](modules/domains/user/AGENTS.md) (see event/ section) |
| Creating JPA adapter | [`modules/domains/user/AGENTS.md`](modules/domains/user/AGENTS.md) (see adapter/ section) |

---

## Critical Rules (MUST Follow)

### Architecture Rules

| Rule | DO | DON'T |
|------|-----|-------|
| **Dependency Direction** | Domain ← Application ← Adapter | Domain → anything |
| **Domain Purity** | Pure Kotlin in domain layer | `@Service`, `@Entity` in domain |
| **ID Generation** | `TsidGenerator.generate()` | `UUID.randomUUID()` |
| **Error Handling** | `Result<T, E>` sealed class | throw exceptions |
| **New Domain** | Copy `modules/domains/user/` structure | Invent new patterns |

### Code Style Rules

| Rule | DO | DON'T |
|------|-----|-------|
| **Variables** | `val` (immutable) | `var` unless necessary |
| **Null Handling** | `?.`, `?:`, `let`, `also` | `!!` operator |
| **DTOs** | `data class` | regular class |
| **Value Objects** | `@JvmInline value class` | data class for single values |

### Decision Tree: When to Use What

```
Need new entity ID?
  └─→ Use TSID: UserId(TsidGenerator.generate())
  └─→ See: modules/common/AGENTS.md

Operation can fail?
  └─→ Return Result<Success, Error>
  └─→ Define sealed interface for error types
  └─→ See: modules/common/AGENTS.md

Creating new domain?
  └─→ Copy modules/domains/user/ structure exactly
  └─→ See: modules/domains/user/AGENTS.md

Adding UseCase/Port interface?
  └─→ Follow patterns in modules/core/
  └─→ See: modules/core/AGENTS.md

Adding Spring dependency to domain?
  └─→ STOP. Move it to application or adapter layer.
  └─→ See: modules/core/AGENTS.md
```

---

## Architecture

### Layer Diagram

```
┌─────────────────────────────────────────────────────────────┐
│                    DOMAIN (Pure Kotlin)                      │
│         User, Email, UserStatus, UserCreatedEvent           │
│                              │                               │
│     ┌────────────────────────┼────────────────────────┐     │
│     ▼                        ▼                        ▼     │
│  InputPort              UseCase/Service           OutputPort │
│  (Command)              (@Service here)          (Repository)│
└────────┬───────────────────────────────────────────┬────────┘
         │                                           │
    InputAdapter                               OutputAdapter
   (Controller)                               (JpaRepository)
   apps/service                              modules/domains/*
```

### Module Map

| Layer | Module | Purpose | Spring Allowed? |
|-------|--------|---------|-----------------|
| **App** | `apps/service` | REST API (:8080) | ✅ |
| **App** | `apps/admin` | Admin API (:8081) | ✅ |
| **Domain** | `modules/domains/user` | User business logic | ✅ (service only) |
| **Core** | `modules/core` | Hexagonal abstractions | ❌ NEVER |
| **Infra** | `modules/infrastructure` | Event, Outbox, Saga | ✅ |
| **Infra** | `modules/infrastructure-jpa` | JPA base entities | ✅ |
| **Infra** | `modules/infrastructure-kafka` | Kafka adapters | ✅ |
| **Infra** | `modules/infrastructure-redis` | Redis adapters | ✅ |
| **Support** | `modules/common` | TSID, Result, Pagination | ❌ |
| **Test** | `modules/test-fixtures` | TestContainers utils | ✅ |

### Dependency Rules (Enforced by ArchUnit)

```
✅ ALLOWED                    ❌ FORBIDDEN
App → Domain → Core          Core → anything
App → Infrastructure         Domain → Adapter
Adapter → Domain             Application → Adapter (direct)
```

**Note**: `apps/service/src/test/.../ArchitectureTest.kt` enforces these rules automatically.

---

## Quick Development Commands

### Essential

```bash
make build          # Build (no tests)
make test           # All tests
make format         # Auto-format (ktlint)
make lint           # Check style
```

### Infrastructure

```bash
make infra-up       # Start PostgreSQL, Kafka, Redis
make infra-down     # Stop infrastructure
make dev-service    # infra + Service API
```

### Gradle

```bash
./gradlew :modules:domains:user:test    # Test specific module
./gradlew :apps:service:bootRun         # Run Service API
```

---

## 🚨 AGENTS.md Creation and Update Rules

**This section contains mandatory rules that all AI assistants must follow. Ignoring these will compromise project quality and consistency.**

### ⚡ MANDATORY: When to Create/Update AGENTS.md

AI assistants **must** create or update AGENTS.md files in the following situations:

#### 1. When AGENTS.md Creation is Required

- 📁 **Modules containing 3 or more important files**
- 🔧 **When working on modules with complex business logic**
- 🎯 **When introducing special patterns or conventions** to a module
- ⚠️ **Complex modules where other AIs are likely to make mistakes**
- 🤔 **Modules where you think "This is complicated to explain..."** (Subjective judgment is OK!)
- 🔄 **Modules that are complexly connected to other modules**
- 🌐 **When dealing with tacit knowledge of external libraries/APIs** or **undocumented behavior**

#### 2. When AGENTS.md Update is Required

- ✏️ **When adding/deleting major files** → Update "Key Files" section
- 🔄 **When introducing new patterns** → Update "Code Patterns" section
- 📦 **When changing dependencies** → Update "Dependencies" section
- 🐛 **When discovering new caveats** → Update "Gotchas" section
- 🤦 **When experiencing mistakes or trial-and-error** → Add "AI 어시스턴트를 위한 교훈" section
- 💡 **When applying workarounds or temporary solutions** → Must be documented

### ⚡ HOW TO: AGENTS.md Management Process

```
1️⃣ Start working on module
   ↓
2️⃣ Check if AGENTS.md exists
   ↓
3️⃣ [If not] 3+ files or complex logic? → Create AGENTS.md and add reference to this root file
   [If exists] Verify it matches current state
   ↓
4️⃣ Perform code work
   ↓
5️⃣ Check if AGENTS.md update is needed
   ↓
6️⃣ [If needed] Update AGENTS.md
```

### ⚡ ENFORCEMENT: If These Rules Are Not Followed

- ❌ **Other AI assistants will generate incorrect code**
- ❌ **Hexagonal architecture violations will occur**
- ❌ **Spring dependencies will leak into domain layer**
- ❌ **Repeated mistakes like using UUID instead of TSID**

### 📝 Checklist for AI Assistants Before Completing Work

- [ ] If you modified 3+ files → Did you create/update AGENTS.md?
- [ ] If there's logic that's "complicated to explain" → Did you create AGENTS.md?
- [ ] If you introduced new patterns → Did you document in AGENTS.md?
- [ ] If you changed dependencies → Did you update AGENTS.md Dependencies section?
- [ ] **If you struggled during debugging** → Did you add "AI 어시스턴트를 위한 교훈" section?
- [ ] **If you made a mistake** → Did you record why you made it and how you resolved it?
- [ ] **If you applied a workaround** → Did you specify why it was needed and when it can be removed?

**⚠️ REMEMBER: AGENTS.md management is mandatory, not optional!**

---

## 💪 AGENTS.md Active Utilization Guide

### Core Tool for AI Collaboration

AGENTS.md is not just a document but a **core tool for AI collaboration**:

- 🎯 **Sharing Mistakes**: One AI's mistakes become learning material for all AIs
- 🔄 **Passing on Experience**: Record trial-and-error and debugging processes as-is
- 💡 **Documenting Tacit Knowledge**: Things like "Strangely, it only works this way"
- 🚀 **Improving Efficiency**: Next AI won't repeat the same struggles

### Content That Should Be Actively Recorded

1. **Debugging Journey**: Processes like "I initially thought it was A but it was B"
2. **Parts Where You Struggled**: "I struggled here for 30 minutes, and it turned out..."
3. **Unexpected Behavior**: "It's not in the docs, but in reality..."
4. **Temporary Solutions**: "It's not perfect, but for now this way..."
5. **Realizations**: "Ah! So that's why it works this way!"

### Writing Example

```markdown
## 🤔 AI 어시스턴트를 위한 교훈

### 교훈 1: create() vs reconstitute() 혼동
처음 User 도메인 구현할 때 DB에서 조회한 엔티티를 `create()`로 변환했어요.

- **문제**: 모든 조회마다 `UserCreatedEvent`가 발생하는 버그!
- **실수 원인**: 팩토리 메서드 용도를 혼동
- **해결**: `reconstitute()` 분리 - DB 복원용 (이벤트 X)
- **교훈**: 팩토리 메서드는 용도별로 분리, 이름으로 의도를 명확히 표현
```

### DO

- ✅ Record problems encountered and solutions during actual development
- ✅ Write specifically so other AIs don't repeat the same mistakes
- ✅ Actively document tacit knowledge and special cases not in external documentation
- ✅ Include concrete code examples (correct and incorrect)

### DON'T

- ❌ **Don't imagine and write about difficulties without actually developing**
- ❌ **Don't approach from a human perspective** (This is for AI!)
- ❌ **Don't arbitrarily change the AGENTS.md filename** (e.g., `config.AGENTS.md` ❌)
- ❌ **Don't write lengthy explanations** - Keep it concise and actionable

---

## Testing

### Test Types

| Type | Location | Base Class | Purpose |
|------|----------|------------|---------|
| Unit | `modules/*/src/test` | None | Domain logic, pure functions |
| Integration | `apps/*/src/test` | `PostgresOnlyIntegrationTemplate` | DB + JPA |
| Full Stack | `apps/*/src/test` | `FullStackIntegrationTemplate` | DB + Redis + Kafka |
| Architecture | `apps/service/src/test` | ArchUnit | Enforce hexagonal rules |

### ArchUnit Tests (Auto-Enforced)

`apps/service/src/test/.../ArchitectureTest.kt` enforces:
- Domain cannot depend on Adapter
- Domain cannot use Spring annotations
- Application cannot directly access Adapter
- Controllers must end with `Controller`
- Services must end with `Service`
- JPA entities must end with `JpaEntity`

Run architecture tests: `./gradlew :apps:service:test --tests "*ArchitectureTest*"`

---

## Troubleshooting

| Problem | Cause | Solution |
|---------|-------|----------|
| Domain has Spring dependency | `@Service` in domain | Keep domain pure Kotlin |
| Circular dependency | Bidirectional module refs | Use Port/Adapter pattern |
| JPA Entity in Domain | Missing mapper | Use Mapper: Domain ↔ JPA |
| QueryDSL compile fail | kapt config issue | `./gradlew clean build` |
| Port bind failed | Port in use | `make infra-down` first |
| LazyInitializationException | Outside transaction | Add `@Transactional` |
| Event not published | Missing clearDomainEvents | Check service event handling |

---

## Configuration Reference

| File | Purpose |
|------|---------|
| `gradle/libs.versions.toml` | Version catalog (all dependencies) |
| `gradle/plugins/` | Convention plugins |
| `settings.gradle.kts` | Module structure |
| `docker-compose.yml` | Dev infrastructure |
| `Makefile` | Dev commands |

---

## Quick Reference Card

```
┌─────────────────────────────────────────────────────────────────┐
│                    KOTLIN HEXAGONAL TEMPLATE                     │
├─────────────────────────────────────────────────────────────────┤
│ PRIORITY: Security > Architecture > Domain Purity > Patterns    │
├─────────────────────────────────────────────────────────────────┤
│ NEW ID:        UserId(TsidGenerator.generate())                 │
│ NEW ERROR:     sealed interface XxxError : DomainError          │
│ RETURN TYPE:   Result<Success, XxxError>                        │
│ VALUE OBJECT:  @JvmInline value class Xxx(val value: T)         │
├─────────────────────────────────────────────────────────────────┤
│ FORBIDDEN IN DOMAIN:                                            │
│   ❌ @Service, @Entity, @Component, @Repository                 │
│   ❌ Spring imports, JPA imports                                │
│   ❌ throw exceptions (use Result instead)                      │
│   ❌ UUID (use TSID instead)                                    │
├─────────────────────────────────────────────────────────────────┤
│ REFERENCE IMPLEMENTATION: modules/domains/user/                 │
│ ARCHITECTURE TESTS: apps/service/.../ArchitectureTest.kt        │
├─────────────────────────────────────────────────────────────────┤
│ MODULE AGENTS.md:                                               │
│   📖 User Domain: modules/domains/user/AGENTS.md                │
│   📖 Core:        modules/core/AGENTS.md                        │
│   📖 Common:      modules/common/AGENTS.md                      │
├─────────────────────────────────────────────────────────────────┤
│ COMMANDS:                                                       │
│   make build       make test       make format                  │
│   make infra-up    make dev-service                             │
└─────────────────────────────────────────────────────────────────┘
```

---

## Agent Configuration (`.agent/`)

This project provides dedicated AI assistant settings based on the [everything-claude-code](https://github.com/affaan-m/everything-claude-code) pattern.

### Directory Structure

```
.agent/
├── agents/           # Specialized agents (tdd-guide, architect, code-reviewer)
├── skills/           # Workflow guides (kotlin-patterns, hexagonal-patterns)
├── commands/         # Slash commands (/tdd, /arch-review, /domain-create)
├── rules/            # Always-on rules (kotlin-style, hexagonal-rules, testing-rules)
└── hooks/            # Automation hooks
```

### Quick Commands

| Command | Usage | Description |
|---------|-------|-------------|
| `/tdd` | `/tdd "feature desc"` | Start TDD workflow |
| `/arch-review` | `/arch-review --module user` | Review hexagonal architecture |
| `/domain-create` | `/domain-create order` | Create new domain module |

### Agents

| Agent | Activation | Purpose |
|-------|------------|---------|
| `tdd-guide` | Feature impl, bug fix | Enforce TDD Red-Green-Refactor |
| `architect` | New module, design discussion | Validate hexagonal architecture |
| `code-reviewer` | PR review | Review code quality/security |
| `build-resolver` | Build failure | Resolve Gradle build errors |

**Details**: [`.agent/README.md`](.agent/README.md) reference

---

## Changelog

- 2026-01-21: Added `.agent/` configuration (everything-claude-code pattern)
- 2026-01-18: Major revision with module-specific AGENTS.md linking and mandatory guidelines
- 2026-01-18: Created sub-module AGENTS.md files (user, core, common)
- 2024-XX-XX: Initial AGENTS.md creation
