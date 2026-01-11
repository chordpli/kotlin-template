package com.template.user.application.service

import com.template.common.pagination.CursorPage
import com.template.common.pagination.CursorRequest
import com.template.common.result.Result
import com.template.user.application.port.input.GetUsersQuery
import com.template.user.application.port.input.GetUsersUseCase
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User

/**
 * 페이지네이션된 사용자 목록을 조회하는 서비스.
 *
 * 항상 CursorPage(비어 있을 수 있음)를 포함한 Success를 반환합니다.
 *
 * 참고: Spring 어노테이션(@Service, @Transactional)은 apps 계층에서 적용됩니다.
 */
class GetUsersService(
    private val userRepository: UserRepositoryPort,
) : GetUsersUseCase {
    override fun execute(query: GetUsersQuery): Result<CursorPage<User>, UserError> =
        Result.success(
            userRepository.findAllWithCursor(
                CursorRequest(
                    cursor = query.cursor,
                    limit = query.limit,
                ),
            ),
        )
}
