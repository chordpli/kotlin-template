package com.template.user.adapter.output.persistence

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

/**
 * Spring Data JPA repository for UserJpaEntity.
 */
@Repository
interface UserJpaRepository : JpaRepository<UserJpaEntity, UUID> {

    fun findByEmail(email: String): UserJpaEntity?

    fun existsByEmail(email: String): Boolean
}
