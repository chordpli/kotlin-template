/**
 * API Application Module
 *
 * Spring Boot REST API that integrates all domain modules.
 */
plugins {
    id("template.application-conventions")
    id("template.jpa-conventions")
}

dependencies {
    // Domain modules
    "implementation"(projects.modules.common)
    "implementation"(projects.modules.core)
    "implementation"(projects.modules.infrastructure)
    "implementation"(projects.modules.user)

    // Kotlin
    "implementation"(libs.bundles.kotlin.core)

    // Spring Web
    "implementation"(libs.bundles.spring.web)

    // Spring Data & Database
    "implementation"(libs.bundles.spring.data)
    "runtimeOnly"(libs.postgresql)
    "runtimeOnly"(libs.h2)

    // QueryDSL
    "implementation"(libs.bundles.querydsl)
    "kapt"(libs.querydsl.apt) {
        artifact {
            classifier = "jakarta"
        }
    }
    "kapt"(libs.jakarta.annotation.api)
    "kapt"(libs.jakarta.persistence.api)
    // kapt needs access to project module classes
    "kapt"(projects.modules.core)
    "kapt"(projects.modules.common)
    "kapt"(projects.modules.infrastructure)
    "kapt"(projects.modules.user)

    // API Documentation (Swagger)
    "implementation"(libs.springdoc.openapi.starter.webmvc.ui)

    // DevTools
    "compileOnly"(libs.spring.boot.devtools)
    "annotationProcessor"(libs.spring.boot.configuration.processor)

    // Testing
    "testImplementation"(libs.bundles.testing.spring)
    "testRuntimeOnly"(libs.junit.platform.launcher)
}
