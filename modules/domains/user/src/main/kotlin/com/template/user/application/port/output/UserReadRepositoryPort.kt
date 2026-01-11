package com.template.user.application.port.output

import com.template.core.application.port.output.CursorPagingReadRepository
import com.template.user.application.query.UserReadModel

/**
 * 사용자 읽기 연산을 위한 출력 포트(Driven 포트).
 *
 * 이 포트는 UserReadModel을 사용하여 사용자 데이터에 대한 읽기 전용 접근을 제공합니다.
 * UserRepositoryPort와 분리된 이유:
 * - 최적화된 읽기 쿼리 (전체 애그리거트 대신 프로젝션)
 * - CQRS 패턴 (읽기와 쓰기 모델 분리)
 * - 읽기 복제본이나 캐싱 사용 가능성
 *
 * CursorPagingReadRepository로부터 상속:
 * - findById(id: Long): UserReadModel?
 * - existsById(id: Long): Boolean
 * - count(): Long
 * - findAllWithCursor(request: CursorRequest): CursorPage<UserReadModel>
 */
interface UserReadRepositoryPort : CursorPagingReadRepository<UserReadModel, Long> {
    /**
     * 이메일 주소로 사용자를 조회합니다.
     *
     * 기본 리포지토리에서 제공하지 않는 사용자 전용 쿼리 메서드입니다.
     *
     * @param email 사용자의 이메일 주소
     * @return 찾으면 UserReadModel, 그렇지 않으면 null
     */
    fun findByEmail(email: String): UserReadModel?
}
