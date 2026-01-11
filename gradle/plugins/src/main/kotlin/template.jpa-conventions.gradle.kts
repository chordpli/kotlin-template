/**
 * JPA conventions for modules using JPA/Hibernate.
 *
 * Provides:
 * - Kotlin JPA plugin (AllOpen for entities - @Entity, @MappedSuperclass, @Embeddable)
 * - KAPT for QueryDSL annotation processing
 * - Proper source set configuration for generated code
 */
import org.gradle.api.tasks.SourceSetContainer

plugins {
    id("template.kotlin-conventions")
    kotlin("plugin.jpa")
    kotlin("kapt")
}

// Explicitly apply kotlin-conventions to ensure it's applied to target project
pluginManager.apply("template.kotlin-conventions")

kapt {
    correctErrorTypes = true
    includeCompileClasspath = false
}

// Add KAPT generated sources to source sets
afterEvaluate {
    extensions.findByType<SourceSetContainer>()?.let { sourceSets ->
        sourceSets.named("main") {
            java.srcDir("${layout.buildDirectory.get()}/generated/source/kapt/main")
        }
    }
}

// Ensure ktlint runs after kapt to avoid dependency issues
tasks.matching { it.name.startsWith("runKtlintCheck") }.configureEach {
    mustRunAfter(tasks.matching { it.name == "kaptKotlin" })
    mustRunAfter(tasks.matching { it.name == "kaptGenerateStubsKotlin" })
}
