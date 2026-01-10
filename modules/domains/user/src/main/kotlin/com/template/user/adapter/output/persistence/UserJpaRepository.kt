package com.template.user.adapter.output.persistence

import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

/**
 * Spring Data JPA repository for UserJpaEntity.
 */
@Repository
interface UserJpaRepository : JpaRepository<UserJpaEntity, Long> {
    fun findByEmail(email: String): UserJpaEntity?

    fun existsByEmail(email: String): Boolean

    /**
     * Finds users with cursor-based pagination (forward direction).
     * Returns users with ID greater than the cursor, ordered by ID ascending.
     */
    @Query("SELECT u FROM UserJpaEntity u WHERE u.id > :cursor ORDER BY u.id ASC")
    fun findByCursorForward(
        cursor: Long,
        pageable: Pageable,
    ): List<UserJpaEntity>

    /**
     * Finds users with cursor-based pagination (backward direction).
     * Returns users with ID less than the cursor, ordered by ID descending.
     */
    @Query("SELECT u FROM UserJpaEntity u WHERE u.id < :cursor ORDER BY u.id DESC")
    fun findByCursorBackward(
        cursor: Long,
        pageable: Pageable,
    ): List<UserJpaEntity>

    /**
     * Finds users from the beginning (no cursor).
     */
    @Query("SELECT u FROM UserJpaEntity u ORDER BY u.id ASC")
    fun findFromStart(pageable: Pageable): List<UserJpaEntity>
}
