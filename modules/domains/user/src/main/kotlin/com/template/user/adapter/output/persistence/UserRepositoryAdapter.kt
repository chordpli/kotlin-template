package com.template.user.adapter.output.persistence

import com.template.common.pagination.CursorPage
import com.template.common.pagination.CursorRequest
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.domain.PageRequest
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Repository

private val logger = KotlinLogging.logger {}

/**
 * Adapter implementing UserRepositoryPort using JPA.
 *
 * This adapter translates between the domain model and JPA entities,
 * keeping the domain layer clean of persistence concerns.
 *
 * Supports cursor-based pagination for scalable data access.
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

        val entity =
            if (existingEntity != null) {
                mapper.updateEntity(existingEntity, aggregate)
            } else {
                mapper.toEntity(aggregate)
            }

        val savedEntity = jpaRepository.save(entity)
        return mapper.toDomain(savedEntity)
    }

    override fun findById(id: UserId): User? = jpaRepository.findByIdOrNull(id.value)?.let { mapper.toDomain(it) }

    override fun existsById(id: UserId): Boolean = jpaRepository.existsById(id.value)

    override fun deleteById(id: UserId) {
        jpaRepository.deleteById(id.value)
    }

    override fun findAll(): List<User> = mapper.toDomainList(jpaRepository.findAll())

    override fun findByEmail(email: Email): User? = jpaRepository.findByEmail(email.value)?.let { mapper.toDomain(it) }

    override fun existsByEmail(email: Email): Boolean = jpaRepository.existsByEmail(email.value)

    override fun findAllWithCursor(request: CursorRequest): CursorPage<User> {
        logger.debug { "Finding users with cursor: ${request.cursor}, limit: ${request.limit}" }

        // Fetch one more than limit to determine if there are more pages
        val pageable = PageRequest.of(0, request.limit + 1)

        val cursor = request.cursor
        val entities =
            when {
                cursor == null -> {
                    // First page - no cursor
                    jpaRepository.findFromStart(pageable)
                }
                request.direction == CursorRequest.Direction.FORWARD -> {
                    jpaRepository.findByCursorForward(cursor, pageable)
                }
                else -> {
                    // Backward direction - reverse the results to maintain consistent ordering
                    jpaRepository.findByCursorBackward(cursor, pageable).reversed()
                }
            }

        val users = mapper.toDomainList(entities)

        return CursorPage.of(
            items = users,
            request = request,
            idExtractor = { it.id.value },
            totalCount = null, // Omit for performance; can be fetched separately if needed
        )
    }

    override fun count(): Long = jpaRepository.count()
}
