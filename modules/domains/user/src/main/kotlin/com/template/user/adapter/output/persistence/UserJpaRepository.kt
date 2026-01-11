package com.template.user.adapter.output.persistence

import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

/**
 * UserJpaEntity를 위한 Spring Data JPA 리포지토리.
 */
@Repository
interface UserJpaRepository : JpaRepository<UserJpaEntity, Long> {
    fun findByEmail(email: String): UserJpaEntity?

    fun existsByEmail(email: String): Boolean

    /**
     * 커서 기반 페이지네이션으로 사용자를 조회합니다 (정방향).
     * 커서보다 큰 ID를 가진 사용자를 ID 오름차순으로 반환합니다.
     */
    @Query("SELECT u FROM UserJpaEntity u WHERE u.id > :cursor ORDER BY u.id ASC")
    fun findByCursorForward(
        cursor: Long,
        pageable: Pageable,
    ): List<UserJpaEntity>

    /**
     * 커서 기반 페이지네이션으로 사용자를 조회합니다 (역방향).
     * 커서보다 작은 ID를 가진 사용자를 ID 내림차순으로 반환합니다.
     */
    @Query("SELECT u FROM UserJpaEntity u WHERE u.id < :cursor ORDER BY u.id DESC")
    fun findByCursorBackward(
        cursor: Long,
        pageable: Pageable,
    ): List<UserJpaEntity>

    /**
     * 처음부터 사용자를 조회합니다 (커서 없음).
     */
    @Query("SELECT u FROM UserJpaEntity u ORDER BY u.id ASC")
    fun findFromStart(pageable: Pageable): List<UserJpaEntity>
}
