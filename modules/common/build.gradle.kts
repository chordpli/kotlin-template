/**
 * Common Module
 *
 * Shared utilities, extensions, and base classes used across all modules.
 * Should have minimal dependencies and no business logic.
 */
plugins {
    `java-library`
    id("template.library-conventions")
    id("template.kotlin-conventions")
}

dependencies {
    // Kotlin
    "api"(libs.bundles.kotlin.core)

    // Logging
    "api"(libs.bundles.logging)

    // Jakarta APIs (common annotations)
    "api"(libs.jakarta.annotation.api)
    "api"(libs.jakarta.validation.api)

    // ID Generation (TSID)
    "api"(libs.hypersistence.tsid)

    // Spring Web (optional, for web extension functions)
    "compileOnly"(libs.spring.boot.starter.web)

    // Spring TX (optional, for exception handling)
    "compileOnly"(libs.spring.tx)

    // Testing
    "testImplementation"(libs.bundles.testing.unit)
    "testRuntimeOnly"(libs.junit.platform.launcher)
}
