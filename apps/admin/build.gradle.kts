/**
 * Admin Application Module
 *
 * Administrative portal for system management and monitoring.
 */
plugins {
    alias(libs.plugins.spring.boot)
    id("template.application-conventions")
    id("template.jpa-conventions")
}

dependencies {
    // Domain modules
    "implementation"(projects.modules.common)
    "implementation"(projects.modules.core)
    "implementation"(projects.modules.infrastructure)
    "implementation"(projects.modules.infrastructureKafka)
    "implementation"(projects.modules.infrastructureRedis)
    "implementation"(projects.modules.domains.user)

    // Kotlin
    "implementation"(libs.bundles.kotlin.core)

    // Spring Web
    "implementation"(libs.bundles.spring.web)

    // Spring Security
    "implementation"(libs.spring.boot.starter.security)
    "testImplementation"(libs.spring.security.test)

    // Spring Data & Database
    "implementation"(libs.bundles.spring.data)
    "runtimeOnly"(libs.postgresql)
    "runtimeOnly"(libs.h2)

    // Flyway (DB 마이그레이션) - admin에서는 비활성화, service에서 실행
    "implementation"(libs.flyway.core)
    "runtimeOnly"(libs.flyway.database.postgresql)

    // QueryDSL
    "implementation"(libs.bundles.querydsl)
    "kapt"(libs.querydsl.apt) {
        artifact {
            classifier = "jakarta"
        }
    }
    "kapt"(libs.jakarta.annotation.api)
    "kapt"(libs.jakarta.persistence.api)
    "kapt"(projects.modules.core)
    "kapt"(projects.modules.common)
    "kapt"(projects.modules.infrastructure)
    "kapt"(projects.modules.domains.user)

    // API Documentation (Swagger)
    "implementation"(libs.springdoc.openapi.starter.webmvc.ui)

    // DevTools
    "compileOnly"(libs.spring.boot.devtools)
    "annotationProcessor"(libs.spring.boot.configuration.processor)

    // Testing
    "testImplementation"(libs.bundles.testing.spring)
    "testRuntimeOnly"(libs.junit.platform.launcher)
}
