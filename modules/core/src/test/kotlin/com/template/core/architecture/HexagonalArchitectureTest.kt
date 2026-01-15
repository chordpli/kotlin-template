package com.template.core.architecture

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.library.Architectures.layeredArchitecture
import io.kotest.core.spec.style.DescribeSpec
import java.io.File

/**
 * Architecture tests verifying Hexagonal Architecture compliance.
 *
 * These tests ensure:
 * 1. Domain layer has no external dependencies
 * 2. Application layer only depends on domain
 * 3. Adapters depend on application/domain but not on each other
 * 4. Infrastructure dependencies flow inward
 */
class HexagonalArchitectureTest :
    DescribeSpec({

        val importedClasses: JavaClasses = buildClassImporter()

        describe("Hexagonal Architecture Rules") {

            it("domain should not depend on application layer") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("..domain..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("..application..")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("domain should not depend on adapter layer") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("..domain..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("..adapter..")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("domain should not depend on infrastructure") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("..domain..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("..infrastructure..")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("application should not depend on adapter layer") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("..application..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("..adapter..")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("domain should not use Spring annotations") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("..domain..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("org.springframework..")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }
        }

        describe("Layered Architecture") {

            it("should follow layered architecture") {
                val rule =
                    layeredArchitecture()
                        .consideringAllDependencies()
                        .layer("Domain")
                        .definedBy("..domain..")
                        .layer("Application")
                        .definedBy("..application..")
                        .layer("Adapter")
                        .definedBy("..adapter..")
                        .layer("Infrastructure")
                        .definedBy("..infrastructure..")
                        .whereLayer("Domain")
                        .mayNotAccessAnyLayer()
                        .whereLayer("Application")
                        .mayOnlyAccessLayers("Domain")
                        .whereLayer("Adapter")
                        .mayOnlyAccessLayers("Application", "Domain")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }
        }

        describe("Package Structure") {

            it("port.input should only contain interfaces") {
                val rule =
                    classes()
                        .that()
                        .resideInAPackage("..port.input..")
                        .should()
                        .beInterfaces()
                        .orShould()
                        .beRecords()
                        .because("Input ports should only contain interfaces and data classes")
                        .allowEmptyShould(true)

                // Note: data classes are compiled as records in Kotlin
                rule.check(importedClasses)
            }

            it("port.output should only contain interfaces") {
                val rule =
                    classes()
                        .that()
                        .resideInAPackage("..port.output..")
                        .should()
                        .beInterfaces()
                        .because("Output ports should only contain interfaces")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }
        }

        describe("Domain Model Rules") {

            it("value objects should be immutable (no setters)") {
                val rule =
                    classes()
                        .that()
                        .resideInAPackage("..domain.vo..")
                        .should()
                        .haveOnlyFinalFields()
                        .because("Value objects must be immutable")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("domain events should end with 'Event' suffix") {
                val rule =
                    classes()
                        .that()
                        .resideInAPackage("..domain.event..")
                        .and()
                        .areNotInterfaces()
                        .should()
                        .haveSimpleNameEndingWith("Event")
                        .because("Domain events should follow naming convention")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("domain exceptions should extend RuntimeException") {
                val rule =
                    classes()
                        .that()
                        .resideInAPackage("..domain.exception..")
                        .should()
                        .beAssignableTo(RuntimeException::class.java)
                        .because("Domain exceptions should be unchecked")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }
        }

        describe("Application Layer Rules") {

            it("use cases should be interfaces ending with 'UseCase'") {
                val rule =
                    classes()
                        .that()
                        .resideInAPackage("..application.port.input..")
                        .and()
                        .areInterfaces()
                        .and()
                        .haveSimpleNameNotEndingWith("Query")
                        .should()
                        .haveSimpleNameEndingWith("UseCase")
                        .because("Input ports for commands should follow UseCase naming")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("queries should be interfaces ending with 'Query'") {
                val rule =
                    classes()
                        .that()
                        .resideInAPackage("..application.port.input..")
                        .and()
                        .areInterfaces()
                        .and()
                        .haveSimpleNameNotEndingWith("UseCase")
                        .should()
                        .haveSimpleNameEndingWith("Query")
                        .because("Input ports for queries should follow Query naming")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("services should implement use cases") {
                val rule =
                    classes()
                        .that()
                        .resideInAPackage("..application.service..")
                        .and()
                        .haveSimpleNameEndingWith("Service")
                        .should()
                        .implement(
                            com.tngtech.archunit.base.DescribedPredicate.describe("use case interface") { javaClass ->
                                javaClass.interfaces.any { it.name.contains("UseCase") || it.name.contains("Query") }
                            },
                        ).because("Services should implement use case interfaces")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }
        }

        describe("Infrastructure Rules") {

            it("infrastructure should not leak into domain") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("..domain..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage(
                            "jakarta.persistence..",
                            "org.hibernate..",
                            "org.springframework.data..",
                            "org.apache.kafka..",
                            "io.lettuce..",
                        ).because("Domain should be free of infrastructure concerns")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("adapters should not depend on other adapters") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("..adapter.input..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("..adapter.output..")
                        .because("Input adapters should not depend on output adapters")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("persistence entities should be in adapter.output.persistence") {
                val rule =
                    classes()
                        .that()
                        .areAnnotatedWith("jakarta.persistence.Entity")
                        .should()
                        .resideInAPackage("..adapter.output.persistence..")
                        .because("JPA entities should be in persistence adapter package")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }
        }

        describe("Naming Conventions") {

            it("controllers should end with 'Controller'") {
                val rule =
                    classes()
                        .that()
                        .resideInAPackage("..adapter.input.web..")
                        .and()
                        .areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
                        .should()
                        .haveSimpleNameEndingWith("Controller")
                        .because("REST controllers should follow naming convention")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("repositories should end with 'Repository' or 'Adapter'") {
                val rule =
                    classes()
                        .that()
                        .resideInAPackage("..adapter.output.persistence..")
                        .and()
                        .areNotInterfaces()
                        .and()
                        .haveSimpleNameNotEndingWith("Entity")
                        .and()
                        .haveSimpleNameNotEndingWith("Mapper")
                        .should()
                        .haveSimpleNameEndingWith("Repository")
                        .orShould()
                        .haveSimpleNameEndingWith("Adapter")
                        .because("Repository implementations should follow naming convention")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("mappers should end with 'Mapper'") {
                val rule =
                    classes()
                        .that()
                        .resideInAPackage("..adapter..")
                        .and()
                        .haveSimpleNameContaining("Mapper")
                        .should()
                        .haveSimpleNameEndingWith("Mapper")
                        .because("Mapper classes should follow naming convention")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }
        }
    })

/**
 * Build a ClassFileImporter that includes all module output directories.
 */
private fun buildClassImporter(): JavaClasses {
    val projectRoot = findProjectRoot()
    val moduleDirs =
        listOf(
            // Core modules
            "modules/common/build/classes/kotlin/main",
            "modules/infrastructure-jpa/build/classes/kotlin/main",
            "modules/core/build/classes/kotlin/main",
            // Infrastructure modules
            "modules/infrastructure/build/classes/kotlin/main",
            "modules/infrastructure-kafka/build/classes/kotlin/main",
            "modules/infrastructure-redis/build/classes/kotlin/main",
            // Domain modules
            "modules/domains/user/build/classes/kotlin/main",
            // App modules
            "apps/service/build/classes/kotlin/main",
            "apps/admin/build/classes/kotlin/main",
        )

    val importer =
        ClassFileImporter()
            .withImportOption(ImportOption.DoNotIncludeTests())

    val existingDirs =
        moduleDirs
            .map { File(projectRoot, it) }
            .filter { it.exists() && it.isDirectory }

    return if (existingDirs.isNotEmpty()) {
        importer.importPaths(existingDirs.map { it.toPath() })
    } else {
        // Fallback: import from classpath packages
        importer.importPackages("com.template")
    }
}

/**
 * Find the project root directory by looking for settings.gradle.kts
 */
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
