package com.template.common.web

import com.template.common.exception.BusinessException
import com.template.common.exception.DuplicateEntityException
import com.template.common.exception.EntityNotFoundException
import com.template.common.exception.ForbiddenException
import com.template.common.exception.InvalidStateException
import com.template.common.exception.UnauthorizedException
import com.template.common.exception.ValidationException
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.context.request.WebRequest

/**
 * 전역 예외 핸들러의 기본 구현체.
 *
 * 모든 표준 예외에 대한 @ExceptionHandler 어노테이션을 제공합니다.
 * 애플리케이션에서 다음 중 하나를 선택할 수 있습니다:
 * 1. 이 클래스를 @RestControllerAdvice와 함께 직접 사용
 * 2. 커스텀 처리를 위해 AbstractGlobalExceptionHandler를 확장
 *
 * 사용 예시:
 * ```kotlin
 * @RestControllerAdvice
 * class GlobalExceptionHandler : DefaultGlobalExceptionHandler()
 * ```
 *
 * 또는 커스터마이징과 함께:
 * ```kotlin
 * @RestControllerAdvice
 * class GlobalExceptionHandler : DefaultGlobalExceptionHandler() {
 *     override val errorTypeBase = "https://my-api.com/errors"
 *
 *     @ExceptionHandler(MyCustomException::class)
 *     fun handleMyException(ex: MyCustomException, request: WebRequest): ProblemDetail {
 *         // 커스텀 처리
 *     }
 * }
 * ```
 */
@Suppress("TooManyFunctions")
abstract class DefaultGlobalExceptionHandler : AbstractGlobalExceptionHandler() {
    @ExceptionHandler(EntityNotFoundException::class)
    fun onEntityNotFound(
        ex: EntityNotFoundException,
        request: WebRequest,
    ): ProblemDetail = handleEntityNotFound(ex, request)

    @ExceptionHandler(DuplicateEntityException::class)
    fun onDuplicateEntity(
        ex: DuplicateEntityException,
        request: WebRequest,
    ): ProblemDetail = handleDuplicateEntity(ex, request)

    @ExceptionHandler(ValidationException::class)
    fun onValidation(
        ex: ValidationException,
        request: WebRequest,
    ): ProblemDetail = handleValidation(ex, request)

    @ExceptionHandler(UnauthorizedException::class)
    fun onUnauthorized(
        ex: UnauthorizedException,
        request: WebRequest,
    ): ProblemDetail = handleUnauthorized(ex, request)

    @ExceptionHandler(ForbiddenException::class)
    fun onForbidden(
        ex: ForbiddenException,
        request: WebRequest,
    ): ProblemDetail = handleForbidden(ex, request)

    @ExceptionHandler(InvalidStateException::class)
    fun onInvalidState(
        ex: InvalidStateException,
        request: WebRequest,
    ): ProblemDetail = handleInvalidState(ex, request)

    @ExceptionHandler(BusinessException::class)
    fun onBusinessException(
        ex: BusinessException,
        request: WebRequest,
    ): ProblemDetail = handleBusinessException(ex, request)

    @ExceptionHandler(OptimisticLockingFailureException::class)
    fun onOptimisticLockingFailure(
        ex: OptimisticLockingFailureException,
        request: WebRequest,
    ): ProblemDetail = handleOptimisticLockingFailure(ex, request)

    @ExceptionHandler(IllegalArgumentException::class)
    fun onIllegalArgument(
        ex: IllegalArgumentException,
        request: WebRequest,
    ): ProblemDetail = handleIllegalArgument(ex, request)

    @ExceptionHandler(Exception::class)
    fun onGenericException(
        ex: Exception,
        request: WebRequest,
    ): ProblemDetail = handleGenericException(ex, request)
}
