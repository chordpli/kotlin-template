/**
 * 서비스 애플리케이션 모듈
 *
 * 모든 도메인 모듈을 통합하는 Spring Boot REST API.
 */
plugins {
    alias(libs.plugins.spring.boot)
    id("template.application-conventions")
    id("template.jpa-conventions")
}

dependencies {
    // 도메인 모듈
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

    // JWT (JJWT)
    "implementation"(libs.jjwt.api)
    "runtimeOnly"(libs.jjwt.impl)
    "runtimeOnly"(libs.jjwt.jackson)
    "testImplementation"(libs.jjwt.impl)
    "testImplementation"(libs.jjwt.jackson)

    // Spring Data & 데이터베이스
    "implementation"(libs.bundles.spring.data)
    "runtimeOnly"(libs.postgresql)
    "runtimeOnly"(libs.h2)

    // Flyway (DB 마이그레이션)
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
    // kapt는 프로젝트 모듈 클래스에 대한 접근이 필요함
    "kapt"(projects.modules.core)
    "kapt"(projects.modules.common)
    "kapt"(projects.modules.infrastructure)
    "kapt"(projects.modules.domains.user)

    // API 문서화 (Swagger)
    "implementation"(libs.springdoc.openapi.starter.webmvc.ui)

    // 개발 도구
    "compileOnly"(libs.spring.boot.devtools)
    "annotationProcessor"(libs.spring.boot.configuration.processor)

    // 테스트
    "testImplementation"(libs.bundles.testing.spring)
    "testImplementation"(libs.spring.kafka.test)
    "testRuntimeOnly"(libs.junit.platform.launcher)

    // ArchUnit 테스트는 런타임에 모듈 클래스에 대한 명시적 접근이 필요함
    "testImplementation"(projects.modules.common)
    "testImplementation"(projects.modules.core)
    "testImplementation"(projects.modules.infrastructure)
    "testImplementation"(projects.modules.infrastructureKafka)
    "testImplementation"(projects.modules.infrastructureRedis)
    "testImplementation"(projects.modules.domains.user)
}
