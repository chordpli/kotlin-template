# Kotlin Template

Hexagonal Architecture 기반 Kotlin + Spring Boot 멀티모듈 템플릿 프로젝트

## Tech Stack

- **Language**: Kotlin 2.1, Java 21
- **Framework**: Spring Boot 3.4
- **Build**: Gradle 9.2 (Kotlin DSL)
- **Database**: H2 (local), PostgreSQL (dev/prod)
- **Messaging**: Kafka (optional)
- **Cache**: Redis (optional)
- **Documentation**: SpringDoc OpenAPI (Swagger)

## Project Structure

```
kotlin-template/
├── apps/
│   ├── service/          # Service API (port 8080)
│   └── admin/            # Admin API (port 8081)
├── modules/
│   ├── common/           # Shared utilities, exceptions, Result type
│   ├── common-jpa/       # JPA auditing, base entities
│   ├── core/             # Hexagonal core abstractions (ports, use cases)
│   ├── infrastructure/   # Persistence adapters (JPA)
│   ├── infrastructure-kafka/  # Kafka adapters
│   ├── infrastructure-redis/  # Redis adapters
│   ├── domains/
│   │   └── user/         # User domain module
│   └── test-fixtures/    # Shared test utilities
└── gradle/
    └── plugins/          # Convention plugins
```

## Quick Start

### Local Development (H2 In-Memory)

```bash
# Build
make build

# Run Service API
make run-service

# Run Admin API
make run-admin
```

### Development with Infrastructure

```bash
# Start PostgreSQL, Kafka, Redis
make infra-up

# Run with dev profile
make dev-service
```

## Available Commands

| Command | Description |
|---------|-------------|
| `make build` | Build all modules |
| `make test` | Run all tests |
| `make lint` | Check code style (ktlint) |
| `make format` | Format code |
| `make run-service` | Run Service API (8080) |
| `make run-admin` | Run Admin API (8081) |
| `make infra-up` | Start infrastructure |
| `make infra-down` | Stop infrastructure |

## API Documentation

- Service: http://localhost:8080/swagger-ui.html
- Admin: http://localhost:8081/swagger-ui.html

## Architecture

### Hexagonal Architecture (Ports & Adapters)

```
┌─────────────────────────────────────────────────────────────┐
│                      Application                            │
│  ┌─────────────┐    ┌─────────────┐    ┌─────────────┐     │
│  │   Web       │    │   Domain    │    │   Infra     │     │
│  │  (REST)     │───>│  (UseCase)  │<───│   (JPA)     │     │
│  └─────────────┘    └─────────────┘    └─────────────┘     │
│        │                  │                   │             │
│        ▼                  ▼                   ▼             │
│   Controller         Port/Service       Repository         │
└─────────────────────────────────────────────────────────────┘
```

### Key Principles

- **Domain Independence**: Domain modules have no framework dependencies
- **Port-based Communication**: All external communication through ports
- **Transaction via AOP**: Transactions applied at UseCase level, not in domain

## Profiles

| Profile | Database | Kafka | Redis |
|---------|----------|-------|-------|
| `local` | H2 (in-memory) | Disabled | Disabled |
| `dev` | PostgreSQL | Enabled | Enabled |
| `prod` | PostgreSQL | Enabled | Enabled |

## License

MIT
