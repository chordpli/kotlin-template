/**
 * Test Fixtures Module
 *
 * Shared test utilities, builders, and fixtures used across all test modules.
 * Provides reusable test infrastructure to reduce duplication and ensure consistency.
 */
plugins {
    `java-library`
    id("template.library-conventions")
    id("template.kotlin-conventions")
}

dependencies {
    // Project dependencies for building test fixtures
    implementation(projects.modules.common)
    implementation(projects.modules.core)

    // Domain module access for domain-specific builders
    implementation(projects.modules.domains.user)

    // Testing frameworks - exposed as API for consumers
    api(libs.bundles.testing.unit)
    api(libs.mockk)
    api(libs.kotest.assertions.core)
    api(libs.kotest.property)

    // TestContainers for integration tests
    api(libs.testcontainers.core)
    api(libs.testcontainers.junit.jupiter)
    api(libs.testcontainers.postgresql)
    api(libs.testcontainers.kafka)
    api(libs.testcontainers.redis)

    // Spring Test support (optional, for Spring-based test fixtures)
    compileOnly(libs.spring.boot.starter.test)
    compileOnly(libs.spring.boot.starter.data.jpa)

    // Database driver for TestContainers
    runtimeOnly(libs.postgresql)
}
