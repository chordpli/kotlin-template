package com.template.core.domain.model

/**
 * Marker interface for domain entities.
 *
 * Entities are objects that have a distinct identity that runs through time
 * and different representations.
 *
 * Entities:
 * - Have a unique identity
 * - Are mutable (state can change over time)
 * - Equality is based on identity, not attributes
 */
interface Entity<ID> {
    val id: ID
}
