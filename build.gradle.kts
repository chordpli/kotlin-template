/**
 * Kotlin Template - Hexagonal Architecture
 *
 * Multi-module Gradle project with clean hexagonal architecture.
 *
 * Module Structure:
 * - modules/common       : Shared utilities, exceptions, Result type
 * - modules/core         : Hexagonal core abstractions (ports, use cases)
 * - modules/infrastructure : JPA infrastructure (entities, repositories)
 * - modules/user         : User domain with hexagonal implementation
 * - apps/api             : Spring Boot REST API application
 */

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.kotlin.jpa) apply false
    alias(libs.plugins.spring.boot) apply false
}

group = "com.template"
version = "0.0.1-SNAPSHOT"
description = "Kotlin Hexagonal Architecture Template"

subprojects {
    // Apply kotlin-spring and kotlin-jpa plugins after kotlin plugin is applied
    // This ensures Spring-annotated classes and JPA entities are properly opened
    plugins.withId("org.jetbrains.kotlin.jvm") {
        apply(plugin = "org.jetbrains.kotlin.plugin.spring")
        apply(plugin = "org.jetbrains.kotlin.plugin.jpa")
    }
}
