package com.template.user.adapter.output.persistence

import com.template.common.pagination.CursorPage
import com.template.common.pagination.CursorRequest
import com.template.user.application.port.output.UserReadRepositoryPort
import com.template.user.application.query.UserReadModel
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.domain.PageRequest
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Repository

private val logger = KotlinLogging.logger {}

/**
 * Adapter implementing UserReadRepositoryPort using JPA projections.
 *
 * This adapter provides read-only access to user data using the UserReadModel.
 * It uses JPA but projects directly to the read model without loading full aggregates.
 *
 * Benefits:
 * - Lighter memory footprint (no domain objects created)
 * - Can be optimized with database-level projections
 * - Clear separation of read and write concerns
 */
@Repository
class UserReadRepositoryAdapter(
    private val jpaRepository: UserJpaRepository,
) : UserReadRepositoryPort {
    override fun findById(id: Long): UserReadModel? {
        logger.debug { "Finding user read model by id: $id" }
        return jpaRepository.findByIdOrNull(id)?.toReadModel()
    }

    override fun findByEmail(email: String): UserReadModel? {
        logger.debug { "Finding user read model by email: $email" }
        return jpaRepository.findByEmail(email)?.toReadModel()
    }

    override fun findAllWithCursor(request: CursorRequest): CursorPage<UserReadModel> {
        logger.debug { "Finding user read models with cursor: ${request.cursor}, limit: ${request.limit}" }

        val pageable = PageRequest.of(0, request.limit + 1)
        val cursor = request.cursor

        val entities =
            when {
                cursor == null -> jpaRepository.findFromStart(pageable)
                request.direction == CursorRequest.Direction.FORWARD -> {
                    jpaRepository.findByCursorForward(cursor, pageable)
                }
                else -> jpaRepository.findByCursorBackward(cursor, pageable).reversed()
            }

        val readModels = entities.map { it.toReadModel() }

        return CursorPage.of(
            items = readModels,
            request = request,
            idExtractor = { it.id },
            totalCount = null,
        )
    }

    override fun count(): Long = jpaRepository.count()

    private fun UserJpaEntity.toReadModel(): UserReadModel =
        UserReadModel.of(
            id = id,
            email = email,
            firstName = firstName,
            lastName = lastName,
            status = status.name,
            lastLoginAt = lastLoginAt,
            createdAt = createdAt,
        )
}
