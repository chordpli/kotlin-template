package com.template.core.application.port.output

import com.template.common.pagination.CursorPage
import com.template.common.pagination.CursorRequest
import com.template.core.application.query.ReadModel

/**
 * 읽기 모델 쿼리를 위한 출력 포트(구동 포트).
 *
 * 이 인터페이스는 CQRS에서 읽기 전용 데이터 접근을 위한 계약을 정의합니다.
 * Repository(애그리거트용)와 달리 ReadRepository는:
 * - 영속화가 아닌 쿼리에 최적화됨
 * - 애그리거트가 아닌 읽기 모델(프로젝션)을 반환
 * - 읽기 복제본이나 캐싱을 사용할 수 있음
 * - 효율적인 커서 기반 페이지네이션 지원
 *
 * @param T 읽기 모델 타입
 * @param ID 식별자 타입
 */
interface ReadRepository<T : ReadModel, ID> {
    /**
     * 식별자로 읽기 모델을 조회합니다.
     *
     * @param id 식별자
     * @return 찾으면 읽기 모델, 그렇지 않으면 null
     */
    fun findById(id: ID): T?

    /**
     * 주어진 식별자를 가진 읽기 모델이 존재하는지 확인합니다.
     *
     * @param id 식별자
     * @return 존재하면 true, 그렇지 않으면 false
     */
    fun existsById(id: ID): Boolean = findById(id) != null

    /**
     * 모든 읽기 모델의 개수를 반환합니다.
     *
     * @return 총 개수
     */
    fun count(): Long
}

/**
 * 커서 기반 페이지네이션을 지원하는 읽기 리포지토리.
 *
 * 커서 기반 페이지네이션이 오프셋 기반보다 선호되는 이유:
 * - 데이터가 변경되어도 안정적인 결과
 * - 대용량 데이터셋에서 더 나은 성능
 * - 항목 누락이나 중복 없음
 *
 * @param T 읽기 모델 타입
 * @param ID 식별자 타입
 */
interface CursorPagingReadRepository<T : ReadModel, ID> : ReadRepository<T, ID> {
    /**
     * 커서 기반 읽기 모델 페이지를 반환합니다.
     *
     * @param request 커서와 제한을 포함한 커서 페이지네이션 요청
     * @return 항목과 페이지네이션 메타데이터를 포함한 CursorPage
     */
    fun findAllWithCursor(request: CursorRequest): CursorPage<T>
}

/**
 * 검색 기능이 있는 읽기 리포지토리.
 *
 * 읽기 모델에 기본 검색 기능을 제공합니다.
 *
 * @param T 읽기 모델 타입
 * @param ID 식별자 타입
 */
interface SearchableReadRepository<T : ReadModel, ID> : CursorPagingReadRepository<T, ID> {
    /**
     * 주어진 조건과 일치하는 읽기 모델을 검색합니다.
     *
     * @param criteria 검색 조건 (구현체에 따라 다름)
     * @param request 커서 페이지네이션 요청
     * @return 일치하는 항목을 포함한 CursorPage
     */
    fun search(
        criteria: Map<String, Any?>,
        request: CursorRequest,
    ): CursorPage<T>
}

/**
 * 단일 필드 필터링을 지원하는 읽기 리포지토리.
 *
 * "이메일로 조회" 또는 "상태로 조회"와 같은 간단한 조회 패턴에 유용합니다.
 *
 * @param T 읽기 모델 타입
 * @param ID 식별자 타입
 */
interface FilterableReadRepository<T : ReadModel, ID> : ReadRepository<T, ID> {
    /**
     * 주어진 필드 값과 일치하는 읽기 모델을 조회합니다.
     *
     * @param field 필터링할 필드 이름
     * @param value 일치시킬 값
     * @return 일치하는 읽기 모델 목록
     */
    fun findByField(
        field: String,
        value: Any,
    ): List<T>

    /**
     * 주어진 필드 값과 일치하는 단일 읽기 모델을 조회합니다.
     *
     * @param field 필터링할 필드 이름
     * @param value 일치시킬 값
     * @return 찾으면 읽기 모델, 그렇지 않으면 null
     */
    fun findOneByField(
        field: String,
        value: Any,
    ): T? = findByField(field, value).firstOrNull()
}
