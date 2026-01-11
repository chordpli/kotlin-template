package com.template.user.application.query

import com.template.core.application.query.IdentifiableReadModel
import java.time.Instant

/**
 * 쿼리 연산을 위한 사용자의 읽기 전용 프로젝션.
 *
 * 읽기 전용 연산을 위한 사용자 데이터를 표현하는 경량 DTO입니다.
 * User 애그리거트와 달리 이 모델은:
 * - 비즈니스 로직이 없음
 * - 불변
 * - 미리 계산된/비정규화된 필드를 포함 (예: fullName)
 * - 데이터베이스 쿼리(프로젝션)에서 직접 구성 가능
 *
 * 이러한 분리를 통해:
 * - 전체 애그리거트를 로드하지 않고 최적화된 읽기 쿼리 가능
 * - 쿼리와 커맨드에 대해 다른 데이터 표현 가능
 * - 최종적 일관성 패턴 (CQRS) 지원
 */
data class UserReadModel(
    override val id: Long,
    val email: String,
    val firstName: String,
    val lastName: String,
    val fullName: String,
    val status: String,
    val lastLoginAt: Instant?,
    val createdAt: Instant,
) : IdentifiableReadModel<Long> {
    companion object {
        /**
         * 데이터베이스의 원시 값에서 UserReadModel을 생성합니다.
         */
        fun of(
            id: Long,
            email: String,
            firstName: String,
            lastName: String,
            status: String,
            lastLoginAt: Instant?,
            createdAt: Instant,
        ): UserReadModel =
            UserReadModel(
                id = id,
                email = email,
                firstName = firstName,
                lastName = lastName,
                fullName = "$firstName $lastName",
                status = status,
                lastLoginAt = lastLoginAt,
                createdAt = createdAt,
            )
    }
}
