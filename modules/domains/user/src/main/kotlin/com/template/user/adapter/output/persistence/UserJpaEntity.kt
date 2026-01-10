package com.template.user.adapter.output.persistence

import com.template.user.domain.vo.UserStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EntityListeners
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import jakarta.persistence.Version
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant

/**
 * JPA entity for User persistence.
 *
 * This is an infrastructure concern, separate from the domain model.
 * Use UserMapper to convert between domain and persistence models.
 *
 * Note: ID is passed from the domain layer (TSID generated in domain).
 * Audit fields are managed by JPA EntityListeners.
 */
@Entity
@Table(
    name = "users",
    indexes = [
        Index(name = "idx_users_email", columnList = "email", unique = true),
        Index(name = "idx_users_status", columnList = "status"),
    ],
)
@EntityListeners(AuditingEntityListener::class)
class UserJpaEntity(
    @Id
    @Column(updatable = false, nullable = false)
    val id: Long,
    @Column(nullable = false, unique = true)
    var email: String,
    @Column(nullable = false, length = 50)
    var firstName: String,
    @Column(nullable = false, length = 50)
    var lastName: String,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var status: UserStatus = UserStatus.PENDING_VERIFICATION,
    @Column
    var lastLoginAt: Instant? = null,
) {
    // Audit fields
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

    // Optimistic locking - JPA automatically increments on update
    // Throws OptimisticLockException on concurrent modification
    @Version
    @Column(nullable = false)
    var version: Long = 0
        protected set

    // Soft Delete fields
    @Column
    var deletedAt: Instant? = null

    @Column
    var deletedBy: Long? = null

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as UserJpaEntity
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "UserJpaEntity(id=$id, email=$email, status=$status)"
}
