@file:Suppress("ConstructorParameterNaming")

package com.template.user.domain.model

import com.template.common.result.Result
import com.template.core.domain.model.AbstractAggregateRoot
import com.template.user.domain.error.UserError
import com.template.user.domain.event.UserCreatedEvent
import com.template.user.domain.event.UserDeletedEvent
import com.template.user.domain.event.UserEmailChangedEvent
import com.template.user.domain.event.UserStatusChangedEvent
import com.template.user.domain.event.UserUpdatedEvent
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserName
import com.template.user.domain.vo.UserStatus
import java.time.Instant

/**
 * 사용자 애그리거트 루트.
 *
 * 모든 사용자 관련 비즈니스 로직과 불변 조건을 캡슐화합니다.
 * 인프라스트럭처 의존성이 없는 순수한 도메인 객체입니다.
 */
class User private constructor(
    override val id: UserId,
    private var _email: Email,
    private var _name: UserName,
    private var _status: UserStatus,
    private var _lastLoginAt: Instant?,
    val createdAt: Instant,
) : AbstractAggregateRoot<UserId>() {
    val email: Email get() = _email
    val name: UserName get() = _name
    val status: UserStatus get() = _status
    val lastLoginAt: Instant? get() = _lastLoginAt

    companion object {
        /**
         * 초기 상태로 새 사용자를 생성합니다.
         */
        fun create(
            email: Email,
            name: UserName,
        ): User {
            val user =
                User(
                    id = UserId.generate(),
                    _email = email,
                    _name = name,
                    _status = UserStatus.PENDING_VERIFICATION,
                    _lastLoginAt = null,
                    createdAt = Instant.now(),
                )

            user.registerEvent(
                UserCreatedEvent(
                    userId = user.id,
                    email = email,
                    firstName = name.firstName,
                    lastName = name.lastName,
                ),
            )

            return user
        }

        /**
         * 영속성 저장소에서 사용자를 재구성합니다.
         * 기존 데이터를 로드하는 것이므로 이벤트를 발행하지 않습니다.
         */
        fun reconstitute(
            id: UserId,
            email: Email,
            name: UserName,
            status: UserStatus,
            lastLoginAt: Instant?,
            createdAt: Instant,
        ): User =
            User(
                id = id,
                _email = email,
                _name = name,
                _status = status,
                _lastLoginAt = lastLoginAt,
                createdAt = createdAt,
            )
    }

    /**
     * 사용자의 이름을 변경합니다.
     */
    fun updateName(newName: UserName) {
        if (_name != newName) {
            _name = newName
            registerEvent(
                UserUpdatedEvent(
                    userId = id,
                    firstName = newName.firstName,
                    lastName = newName.lastName,
                ),
            )
        }
    }

    /**
     * 사용자의 이메일을 변경합니다.
     */
    fun changeEmail(newEmail: Email) {
        if (_email != newEmail) {
            val oldEmail = _email
            _email = newEmail
            registerEvent(
                UserEmailChangedEvent(
                    userId = id,
                    oldEmail = oldEmail,
                    newEmail = newEmail,
                ),
            )
        }
    }

    /**
     * 사용자 계정을 활성화합니다.
     * 잘못된 상태 전이를 명시적으로 처리하기 위해 Result를 반환합니다.
     */
    fun activate(): Result<User, UserError> {
        if (!_status.canBeActivated()) {
            return Result.failure(
                UserError.InvalidStatusTransition(
                    currentStatus = _status,
                    targetStatus = UserStatus.ACTIVE,
                ),
            )
        }
        changeStatus(UserStatus.ACTIVE)
        return Result.success(this)
    }

    /**
     * 사용자 계정을 비활성화합니다.
     * 잘못된 상태 전이를 명시적으로 처리하기 위해 Result를 반환합니다.
     */
    fun deactivate(): Result<User, UserError> {
        if (!_status.canBeDeactivated()) {
            return Result.failure(
                UserError.InvalidStatusTransition(
                    currentStatus = _status,
                    targetStatus = UserStatus.INACTIVE,
                ),
            )
        }
        changeStatus(UserStatus.INACTIVE)
        return Result.success(this)
    }

    /**
     * 사용자 계정을 정지합니다.
     * 잘못된 상태 전이를 명시적으로 처리하기 위해 Result를 반환합니다.
     */
    fun suspend(): Result<User, UserError> {
        if (!_status.canBeSuspended()) {
            return Result.failure(
                UserError.InvalidStatusTransition(
                    currentStatus = _status,
                    targetStatus = UserStatus.SUSPENDED,
                ),
            )
        }
        changeStatus(UserStatus.SUSPENDED)
        return Result.success(this)
    }

    /**
     * 사용자를 삭제 상태로 표시합니다 (소프트 삭제).
     * 작업 오류를 명시적으로 처리하기 위해 Result를 반환합니다.
     */
    fun delete(): Result<User, UserError> {
        if (_status == UserStatus.DELETED) {
            return Result.failure(
                UserError.OperationNotAllowed(
                    operation = "delete",
                    reason = "User is already deleted",
                ),
            )
        }
        changeStatus(UserStatus.DELETED)
        registerEvent(UserDeletedEvent(userId = id))
        return Result.success(this)
    }

    /**
     * 로그인 성공을 기록합니다.
     * 작업 오류를 명시적으로 처리하기 위해 Result를 반환합니다.
     */
    fun recordLogin(): Result<User, UserError> {
        if (!_status.canLogin()) {
            return Result.failure(
                UserError.OperationNotAllowed(
                    operation = "login",
                    reason = "User status is $_status",
                ),
            )
        }
        _lastLoginAt = Instant.now()
        return Result.success(this)
    }

    private fun changeStatus(newStatus: UserStatus) {
        val oldStatus = _status
        _status = newStatus
        registerEvent(
            UserStatusChangedEvent(
                userId = id,
                oldStatus = oldStatus,
                newStatus = newStatus,
            ),
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as User
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "User(id=$id, email=$email, status=$status)"
}
