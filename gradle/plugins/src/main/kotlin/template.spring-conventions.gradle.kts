import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    id("template.kotlin-conventions")
    kotlin("plugin.spring")
    id("io.spring.dependency-management")
}

// Explicitly apply kotlin-conventions to ensure it's applied to target project
pluginManager.apply("template.kotlin-conventions")

// Access version catalog for Spring Boot version
val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
val springBootVersion = libs.findVersion("spring-boot").get().toString()

// Exclude detekt from Spring dependency management to prevent Kotlin version conflicts
// Detekt 2.0 uses Kotlin 2.2.x internally
configurations.matching { it.name == "detekt" }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            useVersion("2.2.20")
        }
    }
}

// Spring Boot BOM for consistent dependency versions
dependencyManagement {
    imports {
        mavenBom("org.springframework.boot:spring-boot-dependencies:$springBootVersion")
    }
}
