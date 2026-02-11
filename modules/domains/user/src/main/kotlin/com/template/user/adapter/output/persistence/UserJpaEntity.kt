package com.template.user.adapter.output.persistence

import com.template.user.domain.vo.UserRole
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
 * 사용자 영속성을 위한 JPA 엔티티.
 *
 * 도메인 모델과 분리된 인프라스트럭처 관심사입니다.
 * 도메인과 영속성 모델 간 변환에는 UserMapper를 사용하세요.
 *
 * 참고: ID는 도메인 계층에서 전달됩니다 (도메인에서 TSID 생성).
 * 감사 필드는 JPA EntityListeners에 의해 관리됩니다.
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
    @Column(name = "password_hash", nullable = false)
    var passwordHash: String = "",
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var role: UserRole = UserRole.USER,
    @Column(name = "failed_login_attempts", nullable = false)
    var failedLoginAttempts: Int = 0,
    @Column(name = "locked_until")
    var lockedUntil: Instant? = null,
) {
    // 감사 필드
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

    // 낙관적 잠금 - JPA가 업데이트 시 자동으로 증가시킴
    // 동시 수정 시 OptimisticLockException을 던짐
    @Version
    @Column(nullable = false)
    var version: Long = 0
        protected set

    // 소프트 삭제 필드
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
