/**
 * Common Module
 *
 * Shared utilities, extensions, and base classes used across all modules.
 * Should have minimal dependencies and no business logic.
 */
plugins {
    `java-library`
    id("template.library-conventions")
}

dependencies {
    // Kotlin
    "api"(libs.bundles.kotlin.core)

    // Logging
    "api"(libs.bundles.logging)

    // Jakarta APIs (common annotations)
    "api"(libs.jakarta.annotation.api)
    "api"(libs.jakarta.validation.api)

    // Testing
    "testImplementation"(libs.bundles.testing.unit)
    "testRuntimeOnly"(libs.junit.platform.launcher)
}
