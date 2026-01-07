package com.template.infrastructure.persistence

import jakarta.persistence.Column
import jakarta.persistence.EntityListeners
import jakarta.persistence.Id
import jakarta.persistence.MappedSuperclass
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant
import java.util.UUID

/**
 * Base entity with UUID identifier and auditing fields.
 *
 * Provides:
 * - UUID-based primary key (generated at object creation)
 * - Audit fields (createdAt, createdBy, updatedAt, updatedBy)
 * - Soft delete support (deletedAt, deletedBy)
 *
 * Usage:
 * ```kotlin
 * @Entity
 * @Table(name = "users")
 * class UserJpaEntity(
 *     @Column(nullable = false)
 *     var email: String,
 * ) : BaseEntity()
 * ```
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class BaseEntity {
    @Id
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    open val id: UUID = UUID.randomUUID()

    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()
        protected set

    @CreatedBy
    @Column(updatable = false, columnDefinition = "uuid")
    var createdBy: UUID? = null
        protected set

    @LastModifiedDate
    @Column(nullable = false)
    var updatedAt: Instant = Instant.now()
        protected set

    @LastModifiedBy
    @Column(columnDefinition = "uuid")
    var updatedBy: UUID? = null
        protected set

    @Column
    var deletedAt: Instant? = null
        protected set

    @Column(columnDefinition = "uuid")
    var deletedBy: UUID? = null
        protected set

    /**
     * Returns true if this entity has been soft-deleted.
     */
    val isDeleted: Boolean
        get() = deletedAt != null

    /**
     * Soft deletes this entity.
     */
    fun softDelete(deletedBy: UUID? = null) {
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
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class BaseEntityWithoutSoftDelete {
    @Id
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    open val id: UUID = UUID.randomUUID()

    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()
        protected set

    @CreatedBy
    @Column(updatable = false, columnDefinition = "uuid")
    var createdBy: UUID? = null
        protected set

    @LastModifiedDate
    @Column(nullable = false)
    var updatedAt: Instant = Instant.now()
        protected set

    @LastModifiedBy
    @Column(columnDefinition = "uuid")
    var updatedBy: UUID? = null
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
 * Minimal base entity with only ID field.
 */
@MappedSuperclass
abstract class MinimalBaseEntity {
    @Id
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    open val id: UUID = UUID.randomUUID()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as MinimalBaseEntity
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "${javaClass.simpleName}(id=$id)"
}
