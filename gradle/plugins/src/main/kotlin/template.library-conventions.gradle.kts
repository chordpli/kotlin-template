/**
 * Library conventions for non-executable modules (modules/*).
 *
 * Provides:
 * - Spring dependency management (without Spring Boot plugin)
 * - java-library plugin for proper API/implementation separation
 * - Consistent artifact naming
 */
plugins {
    `java-library`
    id("template.kotlin-conventions")
    id("template.spring-conventions")
}

// Explicitly apply plugins to ensure they're applied to the target project
// The plugins{} block is only for DSL access during script compilation
pluginManager.apply("template.kotlin-conventions")
pluginManager.apply("template.spring-conventions")

// Ensure consistent artifact naming
tasks.jar {
    archiveBaseName.set("template-${project.name}")
}
