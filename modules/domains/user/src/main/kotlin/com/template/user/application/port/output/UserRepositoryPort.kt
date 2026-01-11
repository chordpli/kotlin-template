package com.template.user.application.port.output

import com.template.common.pagination.CursorPage
import com.template.common.pagination.CursorRequest
import com.template.core.application.port.output.Repository
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId

/**
 * 사용자 영속성을 위한 출력 포트(Driven 포트).
 *
 * 애플리케이션 계층이 기대하는 리포지토리 계약입니다.
 * 인프라스트럭처 어댑터가 이 인터페이스를 구현합니다.
 *
 * 확장 가능한 데이터 접근을 위해 커서 기반 페이지네이션을 지원합니다.
 */
interface UserRepositoryPort : Repository<User, UserId> {
    /**
     * 이메일 주소로 사용자를 조회합니다.
     */
    fun findByEmail(email: Email): User?

    /**
     * 주어진 이메일을 가진 사용자가 존재하는지 확인합니다.
     */
    fun existsByEmail(email: Email): Boolean

    /**
     * 커서 기반 페이지네이션을 사용하여 사용자 페이지를 반환합니다.
     *
     * @param request 커서 페이지네이션 요청.
     * @return 사용자와 페이지네이션 메타데이터를 포함하는 CursorPage.
     */
    fun findAllWithCursor(request: CursorRequest): CursorPage<User>

    /**
     * 전체 사용자 수를 반환합니다.
     */
    fun count(): Long
}
