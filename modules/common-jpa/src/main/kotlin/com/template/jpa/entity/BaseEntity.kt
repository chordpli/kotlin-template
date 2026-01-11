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
 * TSID 식별자, 감사 기능, 낙관적 잠금을 포함한 기본 엔티티.
 *
 * 제공 기능:
 * - TSID 기반 기본 키 (시간 정렬 ID, 64비트 Long)
 * - 감사 필드 (createdAt, createdBy, updatedAt, updatedBy)
 * - 소프트 삭제 지원 (deletedAt, deletedBy)
 * - @Version을 통한 낙관적 잠금
 *
 * TSID 장점:
 * - 시간 정렬: UUID보다 더 나은 인덱스 지역성
 * - 컴팩트: UUID의 128비트 대비 64비트
 * - DB 친화적: 네이티브 BIGINT 타입
 *
 * 사용 예시:
 * ```kotlin
 * @Entity
 * @Table(name = "users")
 * class UserJpaEntity(
 *     id: Long,  // 도메인에서 생성된 TSID 전달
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
    // 감사 타임스탬프
    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()
        protected set

    @LastModifiedDate
    @Column(nullable = false)
    var updatedAt: Instant = Instant.now()
        protected set

    // 감사 사용자 ID
    @CreatedBy
    @Column(nullable = false, updatable = false)
    var createdBy: Long = 0
        protected set

    @LastModifiedBy
    @Column(nullable = false)
    var updatedBy: Long = 0
        protected set

    // 낙관적 잠금
    @Version
    @Column(nullable = false)
    var version: Long = 0
        protected set

    // 소프트 삭제 필드
    @Column
    var deletedAt: Instant? = null
        protected set

    @Column
    var deletedBy: Long? = null
        protected set

    /**
     * 이 엔티티가 소프트 삭제되었으면 true를 반환합니다.
     */
    val isDeleted: Boolean
        get() = deletedAt != null

    /**
     * 이 엔티티를 소프트 삭제합니다.
     *
     * @param deletedBy 삭제를 수행하는 사용자의 ID
     */
    fun softDelete(deletedBy: Long? = null) {
        this.deletedAt = Instant.now()
        this.deletedBy = deletedBy
    }

    /**
     * 소프트 삭제된 엔티티를 복원합니다.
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
 * 소프트 삭제 필드가 없는 기본 엔티티.
 *
 * 엔티티에 소프트 삭제가 필요하지 않을 때 사용합니다.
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
 * ID와 버전 필드만 있는 최소 기본 엔티티.
 *
 * 감사 필드가 필요하지 않은 엔티티에 사용합니다.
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
