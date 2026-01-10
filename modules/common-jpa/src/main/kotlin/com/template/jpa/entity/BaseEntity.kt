package com.template.jpa.entity

import com.template.common.id.TsidGenerator
import jakarta.persistence.Column
import jakarta.persistence.EntityListeners
import jakarta.persistence.Id
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.Version
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant

/**
 * Base entity with TSID identifier, auditing, and optimistic locking.
 *
 * Provides:
 * - TSID-based primary key (Time-Sorted ID, 64-bit Long)
 * - Audit fields (createdAt, createdBy, updatedAt, updatedBy)
 * - Soft delete support (deletedAt, deletedBy)
 * - Optimistic locking via @Version
 *
 * TSID Benefits:
 * - Time-sorted: Better index locality than UUID
 * - Compact: 64-bit vs UUID's 128-bit
 * - DB-friendly: Native BIGINT type
 *
 * Usage:
 * ```kotlin
 * @Entity
 * @Table(name = "users")
 * class UserJpaEntity(
 *     id: Long,  // Pass domain-generated TSID
 *     @Column(nullable = false)
 *     var email: String,
 * ) : BaseEntity(id)
 * ```
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class BaseEntity(
    @Id
    @Column(updatable = false, nullable = false)
    open val id: Long = TsidGenerator.generate(),
) {
    // Audit timestamps
    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()
        protected set

    @LastModifiedDate
    @Column(nullable = false)
    var updatedAt: Instant = Instant.now()
        protected set

    // Audit user IDs
    @CreatedBy
    @Column(nullable = false, updatable = false)
    var createdBy: Long = 0
        protected set

    @LastModifiedBy
    @Column(nullable = false)
    var updatedBy: Long = 0
        protected set

    // Optimistic locking
    @Version
    @Column(nullable = false)
    var version: Long = 0
        protected set

    // Soft delete fields
    @Column
    var deletedAt: Instant? = null
        protected set

    @Column
    var deletedBy: Long? = null
        protected set

    /**
     * Returns true if this entity has been soft-deleted.
     */
    val isDeleted: Boolean
        get() = deletedAt != null

    /**
     * Soft deletes this entity.
     *
     * @param deletedBy ID of the user performing the deletion
     */
    fun softDelete(deletedBy: Long? = null) {
        this.deletedAt = Instant.now()
        this.deletedBy = deletedBy
    }

    /**
     * Restores a soft-deleted entity.
     */
    fun restore() {
        this.deletedAt = null
        this.deletedBy = null
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as BaseEntity
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "${javaClass.simpleName}(id=$id)"
}

/**
 * Base entity without soft delete fields.
 *
 * Use when soft delete is not required for the entity.
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class BaseEntityWithoutSoftDelete(
    @Id
    @Column(updatable = false, nullable = false)
    open val id: Long = TsidGenerator.generate(),
) {
    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()
        protected set

    @LastModifiedDate
    @Column(nullable = false)
    var updatedAt: Instant = Instant.now()
        protected set

    @CreatedBy
    @Column(nullable = false, updatable = false)
    var createdBy: Long = 0
        protected set

    @LastModifiedBy
    @Column(nullable = false)
    var updatedBy: Long = 0
        protected set

    @Version
    @Column(nullable = false)
    var version: Long = 0
        protected set

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as BaseEntityWithoutSoftDelete
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "${javaClass.simpleName}(id=$id)"
}

/**
 * Minimal base entity with only ID and version fields.
 *
 * Use for entities that don't need audit fields.
 */
@MappedSuperclass
abstract class MinimalBaseEntity(
    @Id
    @Column(updatable = false, nullable = false)
    open val id: Long = TsidGenerator.generate(),
) {
    @Version
    @Column(nullable = false)
    var version: Long = 0
        protected set

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as MinimalBaseEntity
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "${javaClass.simpleName}(id=$id)"
}
