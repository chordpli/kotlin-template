rootProject.name = "kotlin-template"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

// Plugin management
pluginManagement {
    includeBuild("gradle/plugins")

    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

// Dependency resolution management
@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        mavenCentral()
    }
}

// Core modules
include("modules:common")          // Shared utilities, exceptions, Result type
include("modules:infrastructure-jpa") // JPA auditing, base entities (no business logic)
include("modules:core")            // Hexagonal core abstractions (pure domain)
include("modules:infrastructure")  // Project-specific persistence adapters
include("modules:infrastructure-kafka") // Kafka adapters
include("modules:infrastructure-redis") // Redis adapters
include("modules:test-fixtures")   // Shared test utilities and builders

// Domain modules
include("modules:domains:user")    // User domain (example implementation)

// Application modules
include("apps:service")            // Spring Boot REST API (Service)
include("apps:admin")              // Spring Boot Admin Portal
