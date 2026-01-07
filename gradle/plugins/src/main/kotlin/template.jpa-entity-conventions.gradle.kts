/**
 * JPA Entity conventions for modules with JPA entities that don't need QueryDSL.
 *
 * Provides:
 * - Spring conventions (includes kotlin-conventions)
 * - java-library plugin for api/implementation separation
 * - Kotlin JPA plugin (AllOpen for entities - @Entity, @MappedSuperclass, @Embeddable)
 *
 * Use this for modules that have JPA entities but don't use QueryDSL.
 * For modules with QueryDSL, use jpa-conventions instead.
 */
plugins {
    `java-library`
    id("template.spring-conventions")
    kotlin("plugin.jpa")
}

// Explicitly apply spring-conventions to ensure it's applied to target project
pluginManager.apply("template.spring-conventions")

// Ensure consistent artifact naming
tasks.jar {
    archiveBaseName.set("template-${project.name}")
}
