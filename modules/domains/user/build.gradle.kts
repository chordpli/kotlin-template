/**
 * User Module - Domain Implementation
 *
 * User domain with hexagonal architecture:
 * - domain/     : User aggregate, value objects, domain events
 * - application/: Use cases (input ports), repository ports (output)
 * - adapter/    : REST controllers (input), JPA adapters (output)
 */
plugins {
    `java-library`
    id("template.library-conventions")
    id("template.jpa-conventions")
}

dependencies {
    // Project modules (NO infrastructure dependency - Hexagonal compliance)
    "api"(projects.modules.common)
    "api"(projects.modules.core)

    // Kotlin
    "implementation"(libs.bundles.kotlin.core)

    // Spring
    "implementation"(libs.bundles.spring.core)
    "implementation"(libs.spring.boot.starter.data.jpa)
    "implementation"(libs.spring.boot.starter.data.redis)
    "implementation"(libs.spring.boot.starter.security)
    "implementation"(libs.bouncycastle)

    // QueryDSL
    "implementation"(libs.bundles.querydsl)
    "kapt"(libs.querydsl.apt) {
        artifact {
            classifier = "jakarta"
        }
    }
    "kapt"(libs.jakarta.annotation.api)
    "kapt"(libs.jakarta.persistence.api)
    // kapt needs access to project module classes
    "kapt"(projects.modules.core)
    "kapt"(projects.modules.common)

    // Logging
    "implementation"(libs.bundles.logging)

    // Testing
    "testImplementation"(libs.bundles.testing.unit)
    "testRuntimeOnly"(libs.junit.platform.launcher)
}
