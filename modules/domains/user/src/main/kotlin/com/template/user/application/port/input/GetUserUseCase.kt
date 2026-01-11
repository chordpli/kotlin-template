package com.template.user.application.port.input

import com.template.common.pagination.CursorPage
import com.template.common.result.Result
import com.template.core.application.port.input.Query
import com.template.core.application.port.input.QueryUseCase
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User

/**
 * ID(TSID)로 사용자를 조회하기 위한 쿼리.
 */
data class GetUserByIdQuery(
    val userId: Long,
) : Query

/**
 * 이메일로 사용자를 조회하기 위한 쿼리.
 */
data class GetUserByEmailQuery(
    val email: String,
) : Query

/**
 * 커서 기반 페이지네이션으로 모든 사용자를 조회하기 위한 쿼리.
 *
 * 커서 기반 페이지네이션은 오프셋 기반 페이지네이션에 비해
 * 안정적인 결과와 더 나은 성능을 제공합니다.
 */
data class GetUsersQuery(
    val cursor: Long? = null,
    val limit: Int = DEFAULT_LIMIT,
) : Query {
    init {
        require(limit in MIN_LIMIT..MAX_LIMIT) { "Limit must be between $MIN_LIMIT and $MAX_LIMIT" }
        cursor?.let { require(it > 0) { "Cursor must be positive" } }
    }

    companion object {
        private const val DEFAULT_LIMIT = 20
        private const val MIN_LIMIT = 1
        private const val MAX_LIMIT = 100
    }
}

/**
 * ID로 사용자를 조회하는 유스케이스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 사용자 찾음
 * - 실패: 사용자 찾을 수 없음 에러
 */
interface GetUserByIdUseCase : QueryUseCase<GetUserByIdQuery, Result<User, UserError>>

/**
 * 이메일로 사용자를 조회하는 유스케이스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 사용자 찾음
 * - 실패: 사용자 찾을 수 없음 에러
 */
interface GetUserByEmailUseCase : QueryUseCase<GetUserByEmailQuery, Result<User, UserError>>

/**
 * 커서 기반 페이지네이션으로 여러 사용자를 조회하는 유스케이스.
 *
 * 항상 CursorPage(비어 있을 수 있음)를 포함한 Success를 반환합니다.
 */
interface GetUsersUseCase : QueryUseCase<GetUsersQuery, Result<CursorPage<User>, UserError>>
