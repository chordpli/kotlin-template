package com.template.user.adapter.output.persistence

import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.HashedPassword
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserName
import org.springframework.stereotype.Component

/**
 * User 도메인 모델과 UserJpaEntity 간의 매퍼.
 *
 * 도메인 모델을 영속성 관심사로부터 독립적으로 유지합니다.
 */
@Component
class UserMapper {
    /**
     * 도메인 User를 영속성을 위한 JPA 엔티티로 변환합니다.
     * 도메인에서 생성된 TSID가 엔티티로 직접 전달됩니다.
     */
    fun toEntity(user: User): UserJpaEntity =
        UserJpaEntity(
            id = user.id.value,
            email = user.email.value,
            firstName = user.name.firstName,
            lastName = user.name.lastName,
            status = user.status,
            lastLoginAt = user.lastLoginAt,
            passwordHash = user.passwordHash.value,
            role = user.role,
            failedLoginAttempts = user.failedLoginAttempts,
            lockedUntil = user.lockedUntil,
        )

    /**
     * 도메인 User로부터 기존 JPA 엔티티를 업데이트합니다.
     */
    fun updateEntity(
        entity: UserJpaEntity,
        user: User,
    ): UserJpaEntity {
        entity.email = user.email.value
        entity.firstName = user.name.firstName
        entity.lastName = user.name.lastName
        entity.status = user.status
        entity.lastLoginAt = user.lastLoginAt
        entity.passwordHash = user.passwordHash.value
        entity.role = user.role
        entity.failedLoginAttempts = user.failedLoginAttempts
        entity.lockedUntil = user.lockedUntil
        return entity
    }

    /**
     * JPA 엔티티를 도메인 User로 변환합니다.
     */
    fun toDomain(entity: UserJpaEntity): User =
        User.reconstitute(
            id = UserId.from(entity.id),
            email = Email.of(entity.email),
            name = UserName.of(entity.firstName, entity.lastName),
            status = entity.status,
            lastLoginAt = entity.lastLoginAt,
            passwordHash = HashedPassword.fromStorage(entity.passwordHash),
            role = entity.role,
            failedLoginAttempts = entity.failedLoginAttempts,
            lockedUntil = entity.lockedUntil,
            createdAt = entity.createdAt,
        )

    /**
     * JPA 엔티티 리스트를 도메인 User 리스트로 변환합니다.
     */
    fun toDomainList(entities: List<UserJpaEntity>): List<User> = entities.map { toDomain(it) }
}
