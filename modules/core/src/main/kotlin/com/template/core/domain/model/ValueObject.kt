package com.template.core.domain.model

/**
 * Marker interface for value objects.
 *
 * Value objects are immutable objects that are distinguished only by the
 * state of their properties. They have no conceptual identity.
 *
 * Value Objects:
 * - Are immutable
 * - Have no identity (equality is based on all attributes)
 * - Can be freely shared
 * - Should validate their invariants on creation
 */
interface ValueObject

/**
 * Base class for single-value wrappers (typed primitives).
 *
 * Usage:
 * ```kotlin
 * @JvmInline
 * value class Email(override val value: String) : SingleValueObject<String> {
 *     init {
 *         require(value.contains("@")) { "Invalid email format" }
 *     }
 * }
 * ```
 */
interface SingleValueObject<T> : ValueObject {
    val value: T
}
