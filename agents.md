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

Symbolic links all point to this file: `claude.md`, `gemini.md`, `.clinerules`, `.cursor/rules/general-instructions.mdc`, `.github/copilot-instructions.md`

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

Operation can fail?
  └─→ Return Result<Success, Error>
  └─→ Define sealed class for error types

Creating new domain?
  └─→ Copy modules/domains/user/ structure exactly
  └─→ Follow: domain/model/, domain/vo/, domain/event/, domain/error/
  └─→ Follow: application/port/input/, application/port/output/, application/service/
  └─→ Follow: adapter/output/persistence/

Adding Spring dependency to domain?
  └─→ STOP. Move it to application or adapter layer.
```

### Documentation Style

- Korean docs: Use **~요/~해요** style ("이 기능을 사용해요")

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

## Module AGENTS.md (Create as Needed)

Currently no subdirectory AGENTS.md files exist. Create them when:
- Module has 3+ important files
- Complex business logic exists
- Special patterns introduced
- AI frequently makes mistakes

Planned locations:
- `modules/core/AGENTS.md` - Hexagonal abstractions
- `modules/common/AGENTS.md` - Utilities
- `modules/domains/user/AGENTS.md` - Reference domain implementation
- `modules/infrastructure/AGENTS.md` - Event publishing, Outbox
- `modules/test-fixtures/AGENTS.md` - Test templates

---

## Commands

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

## Key Patterns (Copy These)

### Value Object (ID)

```kotlin
// modules/domains/{domain}/domain/vo/{Name}Id.kt
@JvmInline
value class UserId(override val value: Long) : SingleValueObject<Long> {
    companion object {
        fun generate(): UserId = UserId(TsidGenerator.generate())
        fun from(value: Long): UserId = UserId(value)
    }
}
```

### Value Object (Validated String)

```kotlin
// modules/domains/{domain}/domain/vo/{Name}.kt
@JvmInline
value class Email(override val value: String) : SingleValueObject<String> {
    init {
        require(value.matches(EMAIL_REGEX)) { "Invalid email format: $value" }
    }
    companion object {
        private val EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@(.+)$".toRegex()
        fun from(value: String): Email = Email(value)
    }
}
```

### UseCase + Service

```kotlin
// Port: modules/domains/{domain}/application/port/input/{Name}UseCase.kt
interface CreateUserUseCase : UseCase<CreateUserCommand, Result<User, UserError>>
data class CreateUserCommand(val email: String, val name: String) : Command

// Service: modules/domains/{domain}/application/service/{Name}Service.kt
@Service
@Transactional
class CreateUserService(
    private val userRepository: UserRepositoryPort,
    private val eventPublisher: EventPublisher,
) : CreateUserUseCase {
    override fun execute(command: CreateUserCommand): Result<User, UserError> {
        // 1. Validate → 2. Create domain → 3. Save → 4. Publish events
        val user = User.create(Email.from(command.email), UserName.from(command.name))
        val saved = userRepository.save(user)
        eventPublisher.publishAll(saved.domainEvents())
        saved.clearDomainEvents()
        return Result.Success(saved)
    }
}
```

### Domain Event

```kotlin
// modules/domains/{domain}/domain/event/{Name}Event.kt
data class UserCreatedEvent(
    override val eventId: Long = TsidGenerator.generate(),
    override val occurredAt: Instant = Instant.now(),
    val userId: UserId,
    val email: Email,
) : DomainEvent {
    override val aggregateType: String = "User"
    override val aggregateId: String = userId.value.toString()
    override val eventType: String = "com.template.user.user-created"
}
```

### Controller

```kotlin
// apps/service/src/main/kotlin/.../web/{domain}/{Name}Controller.kt
@RestController
@RequestMapping("/api/v1/users")
class UserController(private val createUserUseCase: CreateUserUseCase) {
    @PostMapping
    fun createUser(@Valid @RequestBody request: CreateUserRequest): ResponseEntity<UserResponse> {
        return when (val result = createUserUseCase.execute(CreateUserCommand(request.email, request.name))) {
            is Result.Success -> ResponseEntity.created(URI.create("/api/v1/users/${result.value.id.value}"))
                .body(UserResponse.from(result.value))
            is Result.Failure -> handleError(result.error)
        }
    }
}
```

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
│ NEW ERROR:     sealed class XxxError : DomainError              │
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
│ COMMANDS:                                                       │
│   make build       make test       make format                  │
│   make infra-up    make dev-service                             │
└─────────────────────────────────────────────────────────────────┘
```

---

## Changelog

- 2025-01-18: Major revision for AI optimization (priority hierarchy, decision trees, quick reference)
- 2024-XX-XX: Initial AGENTS.md creation