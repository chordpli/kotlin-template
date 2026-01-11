package com.template.user.application.port.output

import com.template.core.application.port.output.CursorPagingReadRepository
import com.template.user.application.query.UserReadModel

/**
 * Output port (driven port) for user read operations.
 *
 * This port provides read-only access to user data using the UserReadModel.
 * It is separate from UserRepositoryPort to enable:
 * - Optimized read queries (projections instead of full aggregates)
 * - CQRS pattern (separate read and write models)
 * - Potential use of read replicas or caching
 *
 * Inherits from CursorPagingReadRepository:
 * - findById(id: Long): UserReadModel?
 * - existsById(id: Long): Boolean
 * - count(): Long
 * - findAllWithCursor(request: CursorRequest): CursorPage<UserReadModel>
 */
interface UserReadRepositoryPort : CursorPagingReadRepository<UserReadModel, Long> {
    /**
     * Finds a user by email address.
     *
     * This is a user-specific query method not provided by the base repository.
     *
     * @param email The user's email address
     * @return UserReadModel if found, null otherwise
     */
    fun findByEmail(email: String): UserReadModel?
}
