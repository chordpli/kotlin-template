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

group = "com.template"
version = "0.0.1-SNAPSHOT"
description = "Kotlin Hexagonal Architecture Template"
