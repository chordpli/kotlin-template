package com.template.user.adapter.output.persistence

import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Repository

private val logger = KotlinLogging.logger {}

/**
 * Adapter implementing UserRepositoryPort using JPA.
 *
 * This adapter translates between the domain model and JPA entities,
 * keeping the domain layer clean of persistence concerns.
 */
@Repository
class UserRepositoryAdapter(
    private val jpaRepository: UserJpaRepository,
    private val mapper: UserMapper,
) : UserRepositoryPort {

    override fun save(aggregate: User): User {
        logger.debug { "Saving user: ${aggregate.id}" }

        // Check if this is a new user or an update
        val existingEntity = jpaRepository.findByIdOrNull(aggregate.id.value)

        val entity = if (existingEntity != null) {
            mapper.updateEntity(existingEntity, aggregate)
        } else {
            mapper.toEntity(aggregate)
        }

        val savedEntity = jpaRepository.save(entity)
        return mapper.toDomain(savedEntity)
    }

    override fun findById(id: UserId): User? {
        return jpaRepository.findByIdOrNull(id.value)?.let { mapper.toDomain(it) }
    }

    override fun existsById(id: UserId): Boolean {
        return jpaRepository.existsById(id.value)
    }

    override fun deleteById(id: UserId) {
        jpaRepository.deleteById(id.value)
    }

    override fun findAll(): List<User> {
        return mapper.toDomainList(jpaRepository.findAll())
    }

    override fun findByEmail(email: Email): User? {
        return jpaRepository.findByEmail(email.value)?.let { mapper.toDomain(it) }
    }

    override fun existsByEmail(email: Email): Boolean {
        return jpaRepository.existsByEmail(email.value)
    }
}
