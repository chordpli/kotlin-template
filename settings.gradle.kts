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
include("modules:core")            // Hexagonal core abstractions (pure domain)
include("modules:infrastructure")  // JPA infrastructure (BaseEntity, adapters)

// Domain modules
include("modules:user")            // User domain (example implementation)

// Application modules
include("apps:api")                // Spring Boot REST API
