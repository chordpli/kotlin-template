package com.template.user.domain.vo

import com.template.core.domain.model.SingleValueObject
import java.util.UUID

/**
 * User identifier value object.
 *
 * Wraps UUID to provide type safety and prevent ID mix-ups.
 */
@JvmInline
value class UserId(override val value: UUID) : SingleValueObject<UUID> {

    companion object {
        fun generate(): UserId = UserId(UUID.randomUUID())

        fun from(value: String): UserId = UserId(UUID.fromString(value))

        fun from(value: UUID): UserId = UserId(value)
    }

    override fun toString(): String = value.toString()
}
