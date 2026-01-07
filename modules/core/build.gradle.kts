/**
 * Core Module - Hexagonal Architecture Abstractions
 *
 * Pure domain module containing:
 * - Domain model interfaces (AggregateRoot, Entity, ValueObject)
 * - Application port interfaces (UseCase, Repository)
 * - Domain event abstractions
 *
 * This module has NO infrastructure dependencies (no JPA, no Spring annotations).
 */
plugins {
    `java-library`
    id("template.library-conventions")
}

afterEvaluate {
    println("=== Plugins applied to :modules:core ===")
    plugins.forEach { p -> println("  - ${p.javaClass.name}") }
    println("=== Has Kotlin plugin: ${plugins.hasPlugin("org.jetbrains.kotlin.jvm")} ===")
}

dependencies {
    // Project modules
    "api"(projects.modules.common)

    // Kotlin
    "implementation"(libs.bundles.kotlin.core)

    // Spring Framework (non-Boot, lightweight) - only for @Service, @Transactional
    "implementation"(libs.bundles.spring.core)

    // Logging
    "implementation"(libs.bundles.logging)

    // Testing
    "testImplementation"(libs.bundles.testing.unit)
    "testRuntimeOnly"(libs.junit.platform.launcher)
}
