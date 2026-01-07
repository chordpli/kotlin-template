package com.template.user.adapter.output.persistence

import com.template.infrastructure.persistence.BaseEntity
import com.template.user.domain.vo.UserStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.Instant

/**
 * JPA entity for User persistence.
 *
 * This is an infrastructure concern, separate from the domain model.
 * Use UserMapper to convert between domain and persistence models.
 */
@Entity
@Table(
    name = "users",
    indexes = [
        Index(name = "idx_users_email", columnList = "email", unique = true),
        Index(name = "idx_users_status", columnList = "status"),
    ],
)
class UserJpaEntity(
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
) : BaseEntity()
