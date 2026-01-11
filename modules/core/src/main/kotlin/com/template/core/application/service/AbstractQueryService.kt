package com.template.core.application.service

import com.template.common.pagination.CursorPage
import com.template.common.pagination.CursorRequest
import com.template.common.result.Result
import com.template.core.application.port.output.CursorPagingReadRepository
import com.template.core.application.port.output.ReadRepository
import com.template.core.application.query.ReadModel

/**
 * 읽기 모델에서 조회하는 쿼리 서비스의 추상 기본 클래스.
 *
 * CQRS에서 쿼리 연산을 위한 공통 기능을 제공합니다:
 * - 읽기 리포지토리 접근
 * - 일반적인 쿼리 패턴을 위한 헬퍼 메서드
 * - Null 안전 연산
 *
 * 쿼리 관심사를 커맨드 관심사(AbstractCommandService)와 분리하여,
 * 읽기 연산의 독립적인 확장과 최적화를 가능하게 합니다.
 *
 * 사용법:
 * ```kotlin
 * @Service
 * class GetUserByIdService(
 *     override val readRepository: UserReadRepositoryPort,
 * ) : AbstractQueryService<UserReadModel, Long>(), GetUserByIdUseCase {
 *
 *     override fun execute(query: GetUserByIdQuery): Result<UserReadModel, UserError> =
 *         findByIdOrError(query.userId) { UserError.NotFound(UserId.from(it)) }
 * }
 * ```
 *
 * @param T 읽기 모델 타입
 * @param ID 식별자 타입
 */
abstract class AbstractQueryService<T : ReadModel, ID> {
    /**
     * 읽기 모델을 쿼리하기 위한 읽기 리포지토리.
     * 구체 구현체에서 제공해야 합니다.
     */
    protected abstract val readRepository: ReadRepository<T, ID>

    /**
     * ID로 읽기 모델을 조회하고, 찾지 못하면 null을 반환합니다.
     *
     * @param id 식별자
     * @return 찾으면 읽기 모델, 그렇지 않으면 null
     */
    protected fun findById(id: ID): T? = readRepository.findById(id)

    /**
     * ID로 읽기 모델을 조회하고, 찾지 못하면 예외를 던집니다.
     *
     * @param id 식별자
     * @param exceptionSupplier 찾지 못했을 때 예외를 생성하는 함수
     * @return 읽기 모델
     * @throws E 읽기 모델을 찾지 못했을 때
     */
    protected fun <E : Exception> findByIdOrThrow(
        id: ID,
        exceptionSupplier: (ID) -> E,
    ): T = findById(id) ?: throw exceptionSupplier(id)

    /**
     * ID로 읽기 모델을 조회하고, Result를 반환합니다.
     *
     * @param id 식별자
     * @param errorSupplier 찾지 못했을 때 에러를 생성하는 함수
     * @return 읽기 모델 또는 에러를 포함한 Result
     */
    protected fun <E> findByIdOrError(
        id: ID,
        errorSupplier: (ID) -> E,
    ): Result<T, E> {
        val readModel = findById(id)
        return if (readModel != null) {
            Result.success(readModel)
        } else {
            Result.failure(errorSupplier(id))
        }
    }

    /**
     * 읽기 모델이 존재하는지 확인합니다.
     *
     * @param id 식별자
     * @return 존재하면 true, 그렇지 않으면 false
     */
    protected fun exists(id: ID): Boolean = readRepository.existsById(id)

    /**
     * 읽기 모델의 총 개수를 반환합니다.
     *
     * @return 개수
     */
    protected fun count(): Long = readRepository.count()
}

/**
 * 커서 기반 페이지네이션을 지원하는 쿼리 서비스.
 *
 * AbstractQueryService를 페이지네이션 기능으로 확장합니다.
 *
 * @param T 읽기 모델 타입
 * @param ID 식별자 타입
 */
abstract class AbstractPagingQueryService<T : ReadModel, ID> : AbstractQueryService<T, ID>() {
    /**
     * 커서 페이지네이션을 지원하는 읽기 리포지토리.
     * 구체 구현체에서 제공해야 합니다.
     */
    protected abstract override val readRepository: CursorPagingReadRepository<T, ID>

    /**
     * 커서 기반 페이지네이션으로 모든 읽기 모델을 조회합니다.
     *
     * @param cursor 페이지네이션 커서 (첫 페이지는 null)
     * @param limit 반환할 최대 항목 수
     * @return 항목과 페이지네이션 메타데이터를 포함한 CursorPage
     */
    protected fun findAllWithCursor(
        cursor: Long?,
        limit: Int,
    ): CursorPage<T> = readRepository.findAllWithCursor(CursorRequest(cursor, limit))
}
