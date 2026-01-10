package com.template.user.adapter.output.persistence

import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserName
import org.springframework.stereotype.Component

/**
 * Mapper between User domain model and UserJpaEntity.
 *
 * Keeps domain model independent of persistence concerns.
 */
@Component
class UserMapper {
    /**
     * Converts a domain User to a JPA entity for persistence.
     * The domain-generated TSID is passed directly to the entity.
     */
    fun toEntity(user: User): UserJpaEntity =
        UserJpaEntity(
            id = user.id.value,
            email = user.email.value,
            firstName = user.name.firstName,
            lastName = user.name.lastName,
            status = user.status,
            lastLoginAt = user.lastLoginAt,
        )

    /**
     * Updates an existing JPA entity from a domain User.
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
        return entity
    }

    /**
     * Converts a JPA entity to a domain User.
     */
    fun toDomain(entity: UserJpaEntity): User =
        User.reconstitute(
            id = UserId.from(entity.id),
            email = Email.of(entity.email),
            name = UserName.of(entity.firstName, entity.lastName),
            status = entity.status,
            lastLoginAt = entity.lastLoginAt,
            createdAt = entity.createdAt,
        )

    /**
     * Converts a list of JPA entities to domain Users.
     */
    fun toDomainList(entities: List<UserJpaEntity>): List<User> = entities.map { toDomain(it) }
}
