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
    id("template.kotlin-conventions")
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
    "implementation"(libs.kotlinx.coroutines.core)

    // Logging
    "implementation"(libs.bundles.logging)

    // CloudEvents 1.0
    "api"(libs.cloudevents.core)
    "api"(libs.cloudevents.json.jackson)

    // Testing
    "testImplementation"(libs.bundles.testing.unit)
    "testImplementation"(libs.kotlinx.coroutines.test)
    "testRuntimeOnly"(libs.junit.platform.launcher)
}
