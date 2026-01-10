package com.template.core.application.port.output

import com.template.common.pagination.CursorPage
import com.template.common.pagination.CursorRequest
import com.template.core.domain.model.AggregateRoot

/**
 * 영속화 연산을 위한 출력 포트(구동 포트).
 *
 * 도메인이 기대하는 리포지토리 계약입니다.
 * 인프라스트럭처 어댑터가 이 인터페이스를 구현합니다.
 *
 * @param T 애그리거트 루트 타입 (AggregateRoot<ID>를 구현해야 함)
 * @param ID 식별자 타입
 */
interface Repository<T : AggregateRoot<ID>, ID> {
    /**
     * 애그리거트를 저장하거나 업데이트합니다.
     */
    fun save(aggregate: T): T

    /**
     * 식별자로 애그리거트를 조회합니다.
     */
    fun findById(id: ID): T?

    /**
     * 주어진 식별자를 가진 애그리거트가 존재하는지 확인합니다.
     */
    fun existsById(id: ID): Boolean

    /**
     * 식별자로 애그리거트를 삭제합니다.
     */
    fun deleteById(id: ID)

    /**
     * 모든 애그리거트를 반환합니다.
     */
    fun findAll(): List<T>
}

/**
 * 추가 쿼리 기능이 있는 확장 리포지토리.
 */
interface ExtendedRepository<T : AggregateRoot<ID>, ID> : Repository<T, ID> {
    /**
     * 모든 애그리거트의 개수를 반환합니다.
     */
    fun count(): Long

    /**
     * 모든 애그리거트를 삭제합니다.
     */
    fun deleteAll()

    /**
     * 다수의 애그리거트를 저장합니다.
     */
    fun saveAll(aggregates: Iterable<T>): List<T>
}

/**
 * 페이지네이션을 지원하는 리포지토리.
 */
interface PagingRepository<T : AggregateRoot<ID>, ID> : ExtendedRepository<T, ID> {
    /**
     * 애그리거트의 페이지를 반환합니다.
     */
    fun findAll(
        page: Int,
        size: Int,
    ): Page<T>
}

/**
 * 간단한 페이지 표현 (오프셋 기반).
 * @deprecated 더 나은 확장성을 위해 CursorPage를 사용하세요.
 */
@Deprecated("커서 기반 페이지네이션을 위해 CursorPage를 사용하세요", ReplaceWith("CursorPage<T>"))
data class Page<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
) {
    val hasNext: Boolean = page < totalPages - 1
    val hasPrevious: Boolean = page > 0
    val isEmpty: Boolean = content.isEmpty()
}

/**
 * 커서 기반 페이지네이션을 지원하는 리포지토리.
 *
 * 커서 기반 페이지네이션은 다음을 제공합니다:
 * - 요청 간 데이터가 변경되어도 안정적인 결과
 * - 대용량 데이터셋에서 더 나은 성능
 * - 항목 누락이나 중복 없음
 */
interface CursorPagingRepository<T : AggregateRoot<ID>, ID> : ExtendedRepository<T, ID> {
    /**
     * 커서 기반 애그리거트 페이지를 반환합니다.
     *
     * @param request 커서와 제한을 포함한 커서 페이지네이션 요청.
     * @return 항목과 페이지네이션 메타데이터를 포함한 CursorPage.
     */
    fun findAllWithCursor(request: CursorRequest): CursorPage<T>
}
