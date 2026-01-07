/**
 * Application conventions for executable Spring Boot modules (apps/*).
 *
 * Provides:
 * - Spring Boot plugin
 * - BootJar configuration
 * - Profile-aware bootRun task
 * - Build info for actuator
 */
plugins {
    id("template.spring-conventions")
    id("org.springframework.boot")
}

// Explicitly apply spring-conventions to ensure it's applied to target project
pluginManager.apply("template.spring-conventions")

// Disable plain jar, only create bootJar
tasks.jar {
    enabled = false
}

// Include build info in actuator
springBoot {
    buildInfo()
}

// Default profile for bootRun
tasks.bootRun {
    systemProperty("spring.profiles.active", findProperty("profile")?.toString() ?: "local")
}
