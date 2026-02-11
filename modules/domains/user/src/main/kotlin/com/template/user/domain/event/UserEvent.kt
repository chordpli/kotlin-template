package com.template.user.domain.event

import com.template.core.domain.event.AbstractDomainEvent
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserStatus

/**
 * 모든 사용자 도메인 이벤트의 기본 클래스.
 *
 * 지원 기능:
 * - 스키마 진화를 위한 이벤트 버전 관리
 * - 분산 추적을 위한 상관 관계 ID
 * - 이벤트 체인 추적을 위한 원인 ID
 *
 * @param userId 사용자 애그리거트 식별자
 * @param version 이 이벤트의 스키마 버전 (기본값: 1)
 * @param correlationId 추적을 위한 선택적 상관 관계 ID
 * @param causationId 이벤트 체인을 위한 선택적 원인 ID
 */
sealed class UserEvent(
    userId: UserId,
    version: Int = 1,
    correlationId: Long? = null,
    causationId: Long? = null,
) : AbstractDomainEvent(
        aggregateType = AGGREGATE_TYPE,
        aggregateId = userId.value.toString(),
        eventVersion = version,
        eventCorrelationId = correlationId,
        eventCausationId = causationId,
    ) {
    companion object {
        const val AGGREGATE_TYPE = "User"
    }
}

/**
 * 새 사용자가 생성될 때 발행되는 이벤트.
 *
 * 스키마 이력:
 * - V1 (초기): userId, email, firstName, lastName
 * - V2 (향후): middleName, locale 필드 추가
 *
 * @see UserCreatedEventUpcaster V1 -> V2 마이그레이션 참조
 */
class UserCreatedEvent(
    val userId: UserId,
    val email: Email,
    val firstName: String,
    val lastName: String,
    correlationId: Long? = null,
    causationId: Long? = null,
) : UserEvent(
        userId = userId,
        version = CURRENT_VERSION,
        correlationId = correlationId,
        causationId = causationId,
    ) {
    companion object {
        /** 이 이벤트의 현재 스키마 버전 */
        const val CURRENT_VERSION = 1
    }
}

/**
 * 사용자의 프로필이 업데이트될 때 발행되는 이벤트.
 */
class UserUpdatedEvent(
    val userId: UserId,
    val firstName: String,
    val lastName: String,
) : UserEvent(userId)

/**
 * 사용자의 이메일이 변경될 때 발행되는 이벤트.
 */
class UserEmailChangedEvent(
    val userId: UserId,
    val oldEmail: Email,
    val newEmail: Email,
) : UserEvent(userId)

/**
 * 사용자의 상태가 변경될 때 발행되는 이벤트.
 */
class UserStatusChangedEvent(
    val userId: UserId,
    val oldStatus: UserStatus,
    val newStatus: UserStatus,
) : UserEvent(userId)

/**
 * 사용자가 삭제될 때 발행되는 이벤트.
 */
class UserDeletedEvent(
    val userId: UserId,
) : UserEvent(userId)

/**
 * 사용자가 로그인에 성공할 때 발행되는 이벤트.
 */
class UserLoggedInEvent(
    val userId: UserId,
    val deviceInfo: String?,
) : UserEvent(userId)

/**
 * 사용자가 로그아웃할 때 발행되는 이벤트.
 */
class UserLoggedOutEvent(
    val userId: UserId,
    val allDevices: Boolean,
) : UserEvent(userId)

/**
 * 로그인 실패 초과로 계정이 잠길 때 발행되는 이벤트.
 */
class UserLockedEvent(
    val userId: UserId,
    val failedAttempts: Int,
) : UserEvent(userId)

/**
 * 사용자가 비밀번호를 변경할 때 발행되는 이벤트.
 */
class UserPasswordChangedEvent(
    val userId: UserId,
) : UserEvent(userId)
