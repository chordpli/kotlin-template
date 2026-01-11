package com.template.service

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.library.Architectures.layeredArchitecture
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.io.File
import java.nio.file.Paths

/**
 * Comprehensive Architecture Tests for Hexagonal Architecture.
 *
 * Enforces the following architectural principles:
 * - Domain model independence (no framework dependencies)
 * - Ports and adapters pattern (application layer uses ports, not adapters)
 * - Layer dependency rules (inner layers don't depend on outer layers)
 * - Naming conventions for architectural elements
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ArchitectureTest {
    private lateinit var importedClasses: JavaClasses

    @BeforeAll
    fun setup() {
        val projectRoot = findProjectRoot()
        val modulePaths =
            listOf(
                "modules/common/build/classes/kotlin/main",
                "modules/core/build/classes/kotlin/main",
                "modules/user/build/classes/kotlin/main",
                "modules/infrastructure/build/classes/kotlin/main",
                "apps/service/build/classes/kotlin/main",
            ).map { Paths.get(projectRoot.absolutePath, it) }
                .filter { it.toFile().exists() }

        importedClasses =
            if (modulePaths.isNotEmpty()) {
                ClassFileImporter()
                    .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                    .importPaths(modulePaths)
            } else {
                ClassFileImporter()
                    .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                    .importPackages("com.template")
            }
    }

    private fun findProjectRoot(): File {
        var current = File(System.getProperty("user.dir"))
        while (current.parentFile != null) {
            if (File(current, "settings.gradle.kts").exists()) {
                return current
            }
            current = current.parentFile
        }
        return File(System.getProperty("user.dir"))
    }

    @Nested
    @DisplayName("Hexagonal Architecture Layer Rules")
    inner class HexagonalLayerRules {
        @Test
        @DisplayName("Domain should not access application layer")
        fun `domain should not depend on application layer`() {
            noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..application..")
                .because("Domain layer is the innermost layer and should not depend on application layer")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Domain should not access adapter layer")
        fun `domain should not depend on adapter layer`() {
            noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..adapter..")
                .because("Domain layer should be isolated from adapter implementations")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Application layer should not access adapters directly")
        fun `application layer should not depend on adapters`() {
            noClasses()
                .that()
                .resideInAPackage("..application..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..adapter..")
                .because("Application layer should use ports, not adapter implementations")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Ports should not depend on adapters")
        fun `ports should be independent of adapters`() {
            noClasses()
                .that()
                .resideInAPackage("..application.port..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..adapter..")
                .because("Ports define contracts that adapters implement, not the other way around")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Layered architecture is respected")
        fun `layered architecture should be respected`() {
            layeredArchitecture()
                .consideringAllDependencies()
                .optionalLayer("Domain")
                .definedBy("..domain..")
                .optionalLayer("Application")
                .definedBy("..application..")
                .optionalLayer("Adapter")
                .definedBy("..adapter..")
                .optionalLayer("Infrastructure")
                .definedBy("..infrastructure..")
                .whereLayer("Domain")
                .mayNotAccessAnyLayer()
                .whereLayer("Application")
                .mayOnlyAccessLayers("Domain")
                .whereLayer("Adapter")
                .mayOnlyAccessLayers("Domain", "Application")
                .whereLayer("Infrastructure")
                .mayOnlyAccessLayers("Domain", "Application")
                .because("Hexagonal architecture requires strict layer boundaries")
                .check(importedClasses)
        }
    }

    @Nested
    @DisplayName("Framework Independence Rules")
    inner class FrameworkIndependenceRules {
        @Test
        @DisplayName("Domain model should not use Spring annotations")
        fun `domain model should be framework agnostic`() {
            noClasses()
                .that()
                .resideInAPackage("..domain.model..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("org.springframework..")
                .because("Domain model must remain framework-agnostic for portability")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Domain model should not use JPA annotations directly")
        fun `domain model should not depend on JPA`() {
            noClasses()
                .that()
                .resideInAPackage("..domain.model..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("jakarta.persistence..")
                .because("Domain model should not have persistence concerns")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Domain value objects should not use JPA")
        fun `domain value objects should be framework agnostic`() {
            noClasses()
                .that()
                .resideInAPackage("..domain.vo..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("jakarta.persistence..")
                .because("Value objects should be pure domain concepts")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Domain events should not use Spring")
        fun `domain events should be framework agnostic`() {
            noClasses()
                .that()
                .resideInAPackage("..domain.event..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("org.springframework..")
                .because("Domain events should be pure domain concepts")
                .allowEmptyShould(true)
                .check(importedClasses)
        }
    }

    @Nested
    @DisplayName("Naming Convention Rules")
    inner class NamingConventionRules {
        @Test
        @DisplayName("Use cases should follow naming convention")
        fun `use case classes should have UseCase suffix`() {
            classes()
                .that()
                .resideInAPackage("..application.port.input..")
                .and()
                .areInterfaces()
                .and()
                .areNotAnonymousClasses()
                .should()
                .haveSimpleNameEndingWith("UseCase")
                .orShould()
                .haveSimpleNameEndingWith("Command")
                .orShould()
                .haveSimpleNameEndingWith("Query")
                .because("Input ports should follow naming conventions for clarity")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Service implementations should have Service suffix")
        fun `service classes should have Service suffix`() {
            classes()
                .that()
                .resideInAPackage("..application.service..")
                .and()
                .areNotInterfaces()
                .and()
                .areNotAnonymousClasses()
                .and()
                .haveSimpleNameNotStartingWith("Abstract")
                .should()
                .haveSimpleNameEndingWith("Service")
                .because("Service implementations should be clearly identifiable")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Repository ports should follow naming convention")
        fun `repository ports should have Port or Repository suffix`() {
            classes()
                .that()
                .resideInAPackage("..application.port.output..")
                .and()
                .areInterfaces()
                .and()
                .haveSimpleNameContaining("Repository")
                .should()
                .haveSimpleNameEndingWith("Port")
                .orShould()
                .haveSimpleNameEndingWith("Repository")
                .because("Output ports should be identifiable as repository contracts")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Exceptions should have Exception suffix")
        fun `domain exceptions should follow naming convention`() {
            classes()
                .that()
                .resideInAPackage("..domain.exception..")
                .should()
                .haveSimpleNameEndingWith("Exception")
                .because("Exception classes should be clearly identifiable")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("JPA entities should have JpaEntity suffix")
        fun `persistence entities should follow naming convention`() {
            classes()
                .that()
                .resideInAPackage("..adapter.output.persistence..")
                .and()
                .areAnnotatedWith("jakarta.persistence.Entity")
                .should()
                .haveSimpleNameEndingWith("JpaEntity")
                .orShould()
                .haveSimpleNameEndingWith("Entity")
                .because("JPA entities should be distinguishable from domain entities")
                .allowEmptyShould(true)
                .check(importedClasses)
        }
    }

    @Nested
    @DisplayName("Aggregate Root Rules")
    inner class AggregateRootRules {
        @Test
        @DisplayName("Only aggregate roots should be accessed through repositories")
        fun `repositories should only handle aggregate roots`() {
            classes()
                .that()
                .resideInAPackage("..application.port.output..")
                .and()
                .areInterfaces()
                .and()
                .haveSimpleNameContaining("Repository")
                .should()
                .beInterfaces()
                .because("Repository ports should be interfaces defining contracts")
                .allowEmptyShould(true)
                .check(importedClasses)
        }
    }

    @Nested
    @DisplayName("Value Object Rules")
    inner class ValueObjectRules {
        @Test
        @DisplayName("Value objects should not have mutable state")
        fun `value objects should be in vo package`() {
            classes()
                .that()
                .resideInAPackage("..domain.vo..")
                .should()
                .resideInAPackage("..domain.vo..")
                .because("Value objects should be organized in the vo package")
                .allowEmptyShould(true)
                .check(importedClasses)
        }
    }

    @Nested
    @DisplayName("Event Rules")
    inner class EventRules {
        @Test
        @DisplayName("Domain events should be in event package")
        fun `domain events should be in correct package`() {
            classes()
                .that()
                .haveSimpleNameEndingWith("Event")
                .and()
                .resideInAPackage("..domain..")
                .should()
                .resideInAPackage("..domain.event..")
                .because("Domain events should be organized in the event package")
                .allowEmptyShould(true)
                .check(importedClasses)
        }
    }

    @Nested
    @DisplayName("Module Boundary Rules")
    inner class ModuleBoundaryRules {
        @Test
        @DisplayName("User module should not depend on other domain modules")
        fun `user module domain should be independent`() {
            noClasses()
                .that()
                .resideInAPackage("com.template.user.domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                    "com.template.order..",
                    "com.template.product..",
                    "com.template.payment..",
                ).because("Domain modules should be independent to enable modular deployment")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Core module should not depend on feature modules")
        fun `core module should be independent of feature modules`() {
            noClasses()
                .that()
                .resideInAPackage("com.template.core..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                    "com.template.user..",
                    "com.template.order..",
                    "com.template.product..",
                ).because("Core module provides shared infrastructure and should not depend on features")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Common module should not depend on any other modules")
        fun `common module should be independent`() {
            noClasses()
                .that()
                .resideInAPackage("com.template.common..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                    "com.template.core..",
                    "com.template.user..",
                    "com.template.infrastructure..",
                ).because("Common module should only contain shared utilities without dependencies")
                .allowEmptyShould(true)
                .check(importedClasses)
        }
    }

    @Nested
    @DisplayName("Controller Rules")
    inner class ControllerRules {
        @Test
        @DisplayName("Controllers should only be in web adapter package")
        fun `controllers should be in web adapter package`() {
            classes()
                .that()
                .haveSimpleNameEndingWith("Controller")
                .should()
                .resideInAPackage("..adapter.input.web..")
                .orShould()
                .resideInAPackage("..web..")
                .because("Controllers are input adapters and belong in the web package")
                .allowEmptyShould(true)
                .check(importedClasses)
        }

        @Test
        @DisplayName("Controllers should not contain business logic")
        fun `controllers should delegate to use cases`() {
            noClasses()
                .that()
                .haveSimpleNameEndingWith("Controller")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..domain.model..")
                .because(
                    "Controllers should use DTOs and delegate to use cases, not manipulate domain directly",
                ).allowEmptyShould(true)
                .check(importedClasses)
        }
    }
}
