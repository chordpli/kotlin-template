package com.template.user.application.query

import com.template.core.application.query.IdentifiableReadModel
import java.time.Instant

/**
 * Read-only projection of User for query operations.
 *
 * This is a lightweight DTO that represents user data for read-only operations.
 * Unlike the User aggregate, this model:
 * - Has no business logic
 * - Is immutable
 * - Contains pre-computed/denormalized fields (like fullName)
 * - Can be constructed directly from database queries (projection)
 *
 * This separation allows:
 * - Optimized read queries without loading full aggregate
 * - Different data representation for queries vs commands
 * - Eventual consistency patterns (CQRS)
 */
data class UserReadModel(
    override val id: Long,
    val email: String,
    val firstName: String,
    val lastName: String,
    val fullName: String,
    val status: String,
    val lastLoginAt: Instant?,
    val createdAt: Instant,
) : IdentifiableReadModel<Long> {
    companion object {
        /**
         * Creates a UserReadModel from raw database values.
         */
        fun of(
            id: Long,
            email: String,
            firstName: String,
            lastName: String,
            status: String,
            lastLoginAt: Instant?,
            createdAt: Instant,
        ): UserReadModel =
            UserReadModel(
                id = id,
                email = email,
                firstName = firstName,
                lastName = lastName,
                fullName = "$firstName $lastName",
                status = status,
                lastLoginAt = lastLoginAt,
                createdAt = createdAt,
            )
    }
}
