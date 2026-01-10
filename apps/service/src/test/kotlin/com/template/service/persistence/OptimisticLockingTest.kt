package com.template.service.persistence

import com.template.user.adapter.output.persistence.UserJpaEntity
import com.template.user.adapter.output.persistence.UserJpaRepository
import com.template.user.domain.vo.UserStatus
import jakarta.persistence.OptimisticLockException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager
import org.springframework.test.context.ActiveProfiles

/**
 * Integration test for Optimistic Locking behavior.
 *
 * Tests that concurrent modifications to the same entity are properly
 * detected and rejected using JPA's @Version mechanism.
 *
 * Scenario:
 * 1. User A loads User entity (version = 0)
 * 2. User B loads same User entity (version = 0)
 * 3. User A updates and saves (version becomes 1)
 * 4. User B tries to update → OptimisticLockException
 */
@DataJpaTest
@ActiveProfiles("test")
class OptimisticLockingTest {
    @Autowired
    private lateinit var userJpaRepository: UserJpaRepository

    @Autowired
    private lateinit var testEntityManager: TestEntityManager

    @Nested
    @DisplayName("Optimistic Locking with @Version")
    inner class OptimisticLockingWithVersion {
        @Test
        @DisplayName("should increment version on each update")
        fun shouldIncrementVersionOnEachUpdate() {
            // Given: Create a new user
            val user =
                UserJpaEntity(
                    id = System.currentTimeMillis(),
                    email = "version-test@example.com",
                    firstName = "Version",
                    lastName = "Test",
                    status = UserStatus.PENDING_VERIFICATION,
                )
            val savedUser = userJpaRepository.saveAndFlush(user)
            assertEquals(0, savedUser.version)

            // When: Update the user
            savedUser.firstName = "Updated"
            val updatedUser = userJpaRepository.saveAndFlush(savedUser)

            // Then: Version should be incremented
            assertEquals(1, updatedUser.version)
        }

        @Test
        @DisplayName("should detect concurrent modification via detached entity")
        fun shouldDetectConcurrentModificationViaDetachedEntity() {
            // Given: Create a user
            val userId = System.currentTimeMillis()
            val user =
                UserJpaEntity(
                    id = userId,
                    email = "concurrent-test@example.com",
                    firstName = "Concurrent",
                    lastName = "Test",
                    status = UserStatus.PENDING_VERIFICATION,
                )
            testEntityManager.persistAndFlush(user)

            // Simulate User A: Load and capture version 0
            val userA = testEntityManager.find(UserJpaEntity::class.java, userId)
            assertNotNull(userA)
            assertEquals(0, userA.version)

            // Detach userA to simulate it being in a different transaction/request
            testEntityManager.detach(userA)

            // Simulate User B: Load, modify, and save (version becomes 1)
            val userB = testEntityManager.find(UserJpaEntity::class.java, userId)
            userB.firstName = "Modified by User B"
            testEntityManager.persistAndFlush(userB)
            testEntityManager.clear() // Clear persistence context

            // Verify User B's change succeeded
            val updatedUser = testEntityManager.find(UserJpaEntity::class.java, userId)
            assertEquals(1, updatedUser.version)
            assertEquals("Modified by User B", updatedUser.firstName)

            // Simulate User A trying to update with stale version (version = 0)
            userA.firstName = "Modified by User A"

            // When & Then: Should throw OptimisticLockException
            assertThrows(OptimisticLockException::class.java) {
                testEntityManager.merge(userA)
                testEntityManager.flush()
            }
        }

        @Test
        @DisplayName("should allow sequential updates from same session")
        fun shouldAllowSequentialUpdatesFromSameSession() {
            // Given: Create a user
            val user =
                UserJpaEntity(
                    id = System.currentTimeMillis(),
                    email = "sequential-test@example.com",
                    firstName = "Sequential",
                    lastName = "Test",
                    status = UserStatus.PENDING_VERIFICATION,
                )
            val savedUser = userJpaRepository.saveAndFlush(user)

            // When: Multiple sequential updates
            savedUser.firstName = "First Update"
            val firstUpdate = userJpaRepository.saveAndFlush(savedUser)

            firstUpdate.firstName = "Second Update"
            val secondUpdate = userJpaRepository.saveAndFlush(firstUpdate)

            secondUpdate.firstName = "Third Update"
            val thirdUpdate = userJpaRepository.saveAndFlush(secondUpdate)

            // Then: All updates should succeed with incrementing versions
            assertEquals(3, thirdUpdate.version)
            assertEquals("Third Update", thirdUpdate.firstName)
        }

        @Test
        @DisplayName("should preserve version across entity reload")
        fun shouldPreserveVersionAcrossEntityReload() {
            // Given: Create and update a user
            val userId = System.currentTimeMillis()
            val user =
                UserJpaEntity(
                    id = userId,
                    email = "reload-test@example.com",
                    firstName = "Reload",
                    lastName = "Test",
                    status = UserStatus.PENDING_VERIFICATION,
                )
            userJpaRepository.saveAndFlush(user)

            // Update twice
            val loaded = userJpaRepository.findById(userId).get()
            loaded.firstName = "Updated"
            userJpaRepository.saveAndFlush(loaded)

            val loaded2 = userJpaRepository.findById(userId).get()
            loaded2.firstName = "Updated Again"
            userJpaRepository.saveAndFlush(loaded2)

            // When: Reload from database
            val reloaded = userJpaRepository.findById(userId).get()

            // Then: Version should reflect all updates
            assertEquals(2, reloaded.version)
            assertEquals("Updated Again", reloaded.firstName)
        }
    }

    @Nested
    @DisplayName("Version behavior with Repository methods")
    inner class VersionBehaviorWithRepositoryMethods {
        @Test
        @DisplayName("should throw exception when merging entity with stale version")
        fun shouldThrowExceptionWhenMergingStaleEntity() {
            // Given: Create a user
            val userId = System.currentTimeMillis()
            val user =
                UserJpaEntity(
                    id = userId,
                    email = "repo-concurrent-test@example.com",
                    firstName = "Repo",
                    lastName = "Test",
                    status = UserStatus.PENDING_VERIFICATION,
                )
            testEntityManager.persistAndFlush(user)

            // Capture original state (version = 0)
            val originalVersion = user.version

            // Update the entity to increment version to 1
            user.firstName = "Fresh Update"
            testEntityManager.persistAndFlush(user)
            testEntityManager.clear()

            // Create a detached entity with stale version (simulating stale client data)
            val staleEntity =
                UserJpaEntity(
                    id = userId,
                    email = "repo-concurrent-test@example.com",
                    firstName = "Stale Update",
                    lastName = "Test",
                    status = UserStatus.PENDING_VERIFICATION,
                )
            // Force old version via reflection
            val versionField = UserJpaEntity::class.java.getDeclaredField("version")
            versionField.isAccessible = true
            versionField.set(staleEntity, originalVersion) // Stale version = 0

            // When & Then: Merge should detect version conflict
            assertThrows(OptimisticLockException::class.java) {
                testEntityManager.merge(staleEntity)
                testEntityManager.flush()
            }
        }

        @Test
        @DisplayName("should allow merge with correct version")
        fun shouldAllowMergeWithCorrectVersion() {
            // Given: Create a user
            val userId = System.currentTimeMillis()
            val user =
                UserJpaEntity(
                    id = userId,
                    email = "merge-test@example.com",
                    firstName = "Merge",
                    lastName = "Test",
                    status = UserStatus.PENDING_VERIFICATION,
                )
            testEntityManager.persistAndFlush(user)
            testEntityManager.clear()

            // Create detached entity with correct version
            val detachedEntity =
                UserJpaEntity(
                    id = userId,
                    email = "merge-test@example.com",
                    firstName = "Updated via Merge",
                    lastName = "Test",
                    status = UserStatus.PENDING_VERIFICATION,
                )
            // Version is 0 (correct current version)

            // When: Merge with correct version
            val merged = testEntityManager.merge(detachedEntity)
            testEntityManager.flush()

            // Then: Should succeed and increment version
            assertEquals(1, merged.version)
            assertEquals("Updated via Merge", merged.firstName)
        }
    }
}
