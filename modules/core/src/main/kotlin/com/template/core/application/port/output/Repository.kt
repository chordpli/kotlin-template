package com.template.core.application.port.output

import com.template.core.domain.model.AggregateRoot

/**
 * Output port (driven port) for persistence operations.
 *
 * This is the repository contract that the domain expects.
 * Infrastructure adapters implement this interface.
 *
 * @param T The aggregate root type
 * @param ID The identifier type
 */
interface Repository<T : AggregateRoot, ID> {
    /**
     * Saves or updates an aggregate.
     */
    fun save(aggregate: T): T

    /**
     * Finds an aggregate by its identifier.
     */
    fun findById(id: ID): T?

    /**
     * Checks if an aggregate with the given identifier exists.
     */
    fun existsById(id: ID): Boolean

    /**
     * Deletes an aggregate by its identifier.
     */
    fun deleteById(id: ID)

    /**
     * Returns all aggregates.
     */
    fun findAll(): List<T>
}

/**
 * Extended repository with additional query capabilities.
 */
interface ExtendedRepository<T : AggregateRoot, ID> : Repository<T, ID> {
    /**
     * Returns the count of all aggregates.
     */
    fun count(): Long

    /**
     * Deletes all aggregates.
     */
    fun deleteAll()

    /**
     * Saves multiple aggregates.
     */
    fun saveAll(aggregates: Iterable<T>): List<T>
}

/**
 * Repository with pagination support.
 */
interface PagingRepository<T : AggregateRoot, ID> : ExtendedRepository<T, ID> {
    /**
     * Returns a page of aggregates.
     */
    fun findAll(page: Int, size: Int): Page<T>
}

/**
 * Simple page representation.
 */
data class Page<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
) {
    val hasNext: Boolean = page < totalPages - 1
    val hasPrevious: Boolean = page > 0
    val isEmpty: Boolean = content.isEmpty()
}
