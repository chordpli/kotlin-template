package com.template.core.application.port.input

/**
 * 유스케이스 커맨드를 위한 마커 인터페이스.
 *
 * 커맨드는 시스템 상태를 변경하려는 의도를 나타냅니다.
 * 커맨드는 다음과 같은 특성을 가져야 합니다:
 * - 불변(Immutable)
 * - 자가 검증(Self-validating)
 * - 행위에 따른 명명 (예: CreateUserCommand)
 */
interface Command

/**
 * 유스케이스 쿼리를 위한 마커 인터페이스.
 *
 * 쿼리는 부작용 없이 데이터를 읽으려는 의도를 나타냅니다.
 * 쿼리는 다음과 같은 특성을 가져야 합니다:
 * - 불변(Immutable)
 * - 조회 대상에 따른 명명 (예: GetUserByIdQuery)
 */
interface Query

/**
 * 커맨드 유스케이스(쓰기 연산)를 위한 입력 포트.
 *
 * 커맨드는 시스템 상태를 변경하고 결과를 반환할 수 있습니다.
 *
 * @param C 커맨드 타입
 * @param R 결과 타입
 */
interface UseCase<in C : Command, out R> {
    /**
     * 커맨드를 실행하고 결과를 반환합니다.
     */
    fun execute(command: C): R
}

/**
 * 쿼리 유스케이스(읽기 연산)를 위한 입력 포트.
 *
 * 쿼리는 부작용 없이 데이터를 조회합니다.
 *
 * @param Q 쿼리 타입
 * @param R 결과 타입
 */
interface QueryUseCase<in Q : Query, out R> {
    /**
     * 쿼리를 실행하고 결과를 반환합니다.
     */
    fun execute(query: Q): R
}

/**
 * 비동기 연산을 위한 suspend 버전의 UseCase.
 */
interface SuspendingUseCase<in C : Command, out R> {
    suspend fun execute(command: C): R
}

/**
 * 비동기 연산을 위한 suspend 버전의 QueryUseCase.
 */
interface SuspendingQueryUseCase<in Q : Query, out R> {
    suspend fun execute(query: Q): R
}
