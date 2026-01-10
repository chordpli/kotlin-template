package com.template.service.architecture

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import io.kotest.core.spec.style.DescribeSpec
import java.io.File

/**
 * Architecture tests verifying module dependencies.
 *
 * Ensures that domain modules do not depend on infrastructure,
 * maintaining clean hexagonal architecture boundaries.
 */
class ModuleDependencyTest :
    DescribeSpec({

        // Import classes from all module output directories
        val importedClasses: JavaClasses = buildClassImporter()

        describe("Module Dependency Rules") {

            it("user domain should not depend on infrastructure module") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("com.template.user.domain..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("com.template.infrastructure..")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("user application should not depend on infrastructure module") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("com.template.user.application..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("com.template.infrastructure..")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("core module should not depend on infrastructure") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("com.template.core..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("com.template.infrastructure..")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("core module should not depend on user module") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("com.template.core..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("com.template.user..")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("common module should not depend on any other module") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("com.template.common..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage(
                            "com.template.core..",
                            "com.template.infrastructure..",
                            "com.template.user..",
                            "com.template.service..",
                        ).allowEmptyShould(true)

                rule.check(importedClasses)
            }
        }

        describe("Framework Independence") {

            it("user domain should not use Spring framework") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("com.template.user.domain..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("org.springframework..")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("user application service should not use Spring annotations") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("com.template.user.application.service..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("org.springframework.stereotype..")
                        .allowEmptyShould(true)

                rule.check(importedClasses)
            }

            it("core module should be framework independent") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("com.template.core..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage(
                            "org.springframework..",
                            "jakarta.persistence..",
                        ).allowEmptyShould(true)

                rule.check(importedClasses)
            }
        }

        describe("Adapter Boundaries") {

            it("persistence adapter should only depend on domain and application ports") {
                val rule =
                    noClasses()
                        .that()
                        .resideInAPackage("com.template.user.adapter.output.persistence..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("com.template.service..")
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
            "modules/common/build/classes/kotlin/main",
            "modules/core/build/classes/kotlin/main",
            "modules/infrastructure/build/classes/kotlin/main",
            "modules/user/build/classes/kotlin/main",
            "apps/service/build/classes/kotlin/main",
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
