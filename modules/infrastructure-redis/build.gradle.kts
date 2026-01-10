plugins {
    `java-library`
    id("template.library-conventions")
    id("template.kotlin-conventions")
}

dependencies {
    "implementation"(projects.modules.common)
    "implementation"(projects.modules.core)

    // Spring Boot Auto-configuration
    "implementation"(libs.spring.boot.starter.actuator)

    // Redis
    "implementation"(libs.spring.boot.starter.data.redis)

    // JSON Serialization
    "implementation"(libs.jackson.module.kotlin)

    // Logging
    "implementation"(libs.kotlin.logging)
}
