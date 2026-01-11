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

    // Kafka
    "implementation"(libs.spring.kafka)

    // Coroutines
    "implementation"(libs.kotlinx.coroutines.core)

    // Logging
    "implementation"(libs.kotlin.logging)

    // JSON Serialization
    "implementation"(libs.jackson.module.kotlin)

    // CloudEvents
    "implementation"(libs.cloudevents.core)
    "implementation"(libs.cloudevents.json.jackson)

    // Testing
    "testImplementation"(libs.spring.kafka.test)
}
