/**
 * Infrastructure Module
 *
 * JPA infrastructure components:
 * - BaseEntity with auditing
 * - Common JPA configurations
 * - Shared persistence utilities
 */
plugins {
    `java-library`
    id("template.library-conventions")
    id("template.jpa-conventions")
}

dependencies {
    // Project modules
    "api"(projects.modules.common)
    "api"(projects.modules.core)

    // Kotlin
    "implementation"(libs.bundles.kotlin.core)

    // Spring Data JPA
    "api"(libs.spring.boot.starter.data.jpa)

    // QueryDSL
    "implementation"(libs.bundles.querydsl)
    "kapt"(libs.querydsl.apt) {
        artifact {
            classifier = "jakarta"
        }
    }
    "kapt"(libs.jakarta.annotation.api)
    "kapt"(libs.jakarta.persistence.api)
    // kapt needs access to project module classes for stub generation
    "kapt"(projects.modules.core)
    "kapt"(projects.modules.common)

    // Logging
    "implementation"(libs.bundles.logging)

    // Testing
    "testImplementation"(libs.bundles.testing.unit)
    "testRuntimeOnly"(libs.junit.platform.launcher)
}
