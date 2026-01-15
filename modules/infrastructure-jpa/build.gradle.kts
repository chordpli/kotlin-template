/**
 * Infrastructure JPA Module
 *
 * JPA infrastructure components shared across modules:
 * - Base entities with auditing
 * - JPA auditing configuration
 * - Common persistence utilities
 *
 * This module is separate from infrastructure to allow
 * modules that don't use JPA to avoid JPA dependencies.
 */
plugins {
    `java-library`
    id("template.library-conventions")
    id("template.jpa-conventions")
}

dependencies {
    // Project modules
    "api"(projects.modules.common)

    // Kotlin
    "implementation"(libs.bundles.kotlin.core)

    // Spring Data JPA
    "api"(libs.spring.boot.starter.data.jpa)

    // QueryDSL (for Q-class generation of base entities)
    "implementation"(libs.bundles.querydsl)
    "kapt"(libs.querydsl.apt) {
        artifact {
            classifier = "jakarta"
        }
    }
    "kapt"(libs.jakarta.annotation.api)
    "kapt"(libs.jakarta.persistence.api)
    "kapt"(projects.modules.common)

    // Logging
    "implementation"(libs.bundles.logging)

    // Testing
    "testImplementation"(libs.bundles.testing.unit)
    "testRuntimeOnly"(libs.junit.platform.launcher)
}
