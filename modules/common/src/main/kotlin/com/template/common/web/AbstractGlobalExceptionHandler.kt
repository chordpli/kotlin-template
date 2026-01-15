package com.template.common.web

import com.template.common.error.ErrorCode
import com.template.common.exception.BusinessException
import com.template.common.exception.DuplicateEntityException
import com.template.common.exception.EntityNotFoundException
import com.template.common.exception.ForbiddenException
import com.template.common.exception.InvalidStateException
import com.template.common.exception.UnauthorizedException
import com.template.common.exception.ValidationException
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.context.request.WebRequest
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler
import java.net.URI
import java.time.Instant

private val logger = KotlinLogging.logger {}

/**
 * RFC 7807 Problem Details를 구현하는 추상 전역 예외 핸들러.
 *
 * RFC 7807은 HTTP API 오류 응답의 표준 형식을 정의합니다:
 * - type: 문제 유형을 식별하는 URI 참조
 * - title: 문제 유형에 대한 짧은 요약
 * - status: HTTP 상태 코드
 * - detail: 이 발생에 대한 사람이 읽을 수 있는 설명
 * - instance: 특정 발생을 식별하는 URI 참조
 *
 * 사용되는 확장 필드:
 * - errorCode: 애플리케이션별 오류 코드
 * - timestamp: 오류 발생 시간
 * - violations: 유효성 검사 오류 목록 (해당하는 경우)
 * - traceId: 요청 추적 ID (가능한 경우)
 *
 * 사용 예시:
 * ```kotlin
 * @RestControllerAdvice
 * class GlobalExceptionHandler : AbstractGlobalExceptionHandler() {
 *     // 앱별 처리가 필요한 경우 메서드를 오버라이드
 * }
 * ```
 */
@Suppress("TooManyFunctions")
abstract class AbstractGlobalExceptionHandler : ResponseEntityExceptionHandler() {
    /**
     * 오류 타입 URI의 기본 URL. 커스터마이징하려면 오버라이드하세요.
     */
    protected open val errorTypeBase: String = "https://api.template.com/errors"

    // ========== 비즈니스 예외 핸들러 ==========

    protected open fun handleEntityNotFound(
        ex: EntityNotFoundException,
        request: WebRequest,
    ): ProblemDetail =
        createProblemDetail(
            errorCode = ErrorCode.ENTITY_NOT_FOUND,
            detail = ex.message,
        ).also {
            logger.warn { "엔티티를 찾을 수 없음: ${ex.message}" }
        }

    protected open fun handleDuplicateEntity(
        ex: DuplicateEntityException,
        request: WebRequest,
    ): ProblemDetail =
        createProblemDetail(
            errorCode = ErrorCode.DUPLICATE_ENTITY,
            detail = ex.message,
        ).also {
            logger.warn { "중복 엔티티: ${ex.message}" }
        }

    protected open fun handleValidation(
        ex: ValidationException,
        request: WebRequest,
    ): ProblemDetail =
        createProblemDetail(
            errorCode = ErrorCode.VALIDATION_ERROR,
            detail = ex.message,
        ).apply {
            if (ex.violations.isNotEmpty()) {
                setProperty("violations", ex.violations)
            }
        }.also {
            logger.warn { "유효성 검사 오류: ${ex.message}" }
        }

    protected open fun handleUnauthorized(
        ex: UnauthorizedException,
        request: WebRequest,
    ): ProblemDetail =
        createProblemDetail(
            errorCode = ErrorCode.UNAUTHORIZED,
            detail = ex.message,
        ).also {
            logger.warn { "인증되지 않음: ${ex.message}" }
        }

    protected open fun handleForbidden(
        ex: ForbiddenException,
        request: WebRequest,
    ): ProblemDetail =
        createProblemDetail(
            errorCode = ErrorCode.FORBIDDEN,
            detail = ex.message,
        ).also {
            logger.warn { "권한 없음: ${ex.message}" }
        }

    protected open fun handleInvalidState(
        ex: InvalidStateException,
        request: WebRequest,
    ): ProblemDetail =
        createProblemDetail(
            errorCode = ErrorCode.BUSINESS_RULE_VIOLATION,
            detail = ex.message,
            customCode = ex.errorCode,
        ).apply {
            ex.currentState?.let { setProperty("currentState", it) }
            ex.targetState?.let { setProperty("targetState", it) }
        }.also {
            logger.warn { "잘못된 상태 전이: ${ex.message}" }
        }

    protected open fun handleBusinessException(
        ex: BusinessException,
        request: WebRequest,
    ): ProblemDetail =
        createProblemDetail(
            errorCode = ErrorCode.BUSINESS_RULE_VIOLATION,
            detail = ex.message,
            customCode = ex.errorCode,
        ).also {
            logger.warn { "비즈니스 예외: ${ex.message}" }
        }

    // ========== 프레임워크 예외 핸들러 ==========

    override fun handleMethodArgumentNotValid(
        ex: MethodArgumentNotValidException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? {
        val violations = ex.bindingResult.fieldErrors.map { "${it.field}: ${it.defaultMessage}" }
        logger.warn { "유효성 검사 오류: $violations" }

        val problemDetail =
            createProblemDetail(
                errorCode = ErrorCode.VALIDATION_ERROR,
                detail = "하나 이상의 필드가 유효성 검사에 실패했습니다",
            ).apply {
                setProperty("violations", violations)
            }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problemDetail)
    }

    protected open fun handleOptimisticLockingFailure(
        ex: OptimisticLockingFailureException,
        request: WebRequest,
    ): ProblemDetail =
        createProblemDetail(
            errorCode = ErrorCode.CONCURRENT_MODIFICATION,
            detail = "리소스가 다른 요청에 의해 수정되었습니다. 새로고침 후 다시 시도해 주세요.",
        ).also {
            logger.warn { "낙관적 잠금 실패: ${ex.message}" }
        }

    protected open fun handleIllegalArgument(
        ex: IllegalArgumentException,
        request: WebRequest,
    ): ProblemDetail =
        createProblemDetail(
            errorCode = ErrorCode.INVALID_ARGUMENT,
            detail = ex.message ?: "잘못된 인자가 제공되었습니다",
        ).also {
            logger.warn { "잘못된 인자: ${ex.message}" }
        }

    protected open fun handleGenericException(
        ex: Exception,
        request: WebRequest,
    ): ProblemDetail {
        logger.error { "예상치 못한 오류: ${ex.message}" }
        return createProblemDetail(
            errorCode = ErrorCode.INTERNAL_ERROR,
            detail = "예상치 못한 오류가 발생했습니다",
        )
    }

    // ========== 헬퍼 메서드 ==========

    /**
     * ErrorCode로부터 ProblemDetail을 생성합니다.
     *
     * @param errorCode 표준 오류 코드
     * @param detail 구체적인 오류 상세 메시지
     * @param customCode 표준 코드를 대체할 선택적 커스텀 오류 코드
     * @param additionalProperties ProblemDetail에 추가할 추가 속성들
     */
    protected fun createProblemDetail(
        errorCode: ErrorCode,
        detail: String,
        customCode: String? = null,
        additionalProperties: Map<String, Any> = emptyMap(),
    ): ProblemDetail =
        ProblemDetail.forStatus(errorCode.status).apply {
            type = URI.create("$errorTypeBase/${errorCode.name.lowercase().replace('_', '-')}")
            title = errorCode.message
            this.detail = detail
            setProperty("errorCode", customCode ?: errorCode.code)
            setProperty("timestamp", Instant.now())
            additionalProperties.forEach { (key, value) -> setProperty(key, value) }
        }

    /**
     * 명시적 매개변수로 ProblemDetail을 생성합니다.
     */
    protected fun createProblemDetail(
        status: HttpStatus,
        type: String,
        title: String,
        detail: String,
        errorCode: String,
    ): ProblemDetail =
        ProblemDetail.forStatus(status).apply {
            this.type = URI.create("$errorTypeBase/$type")
            this.title = title
            this.detail = detail
            setProperty("errorCode", errorCode)
            setProperty("timestamp", Instant.now())
        }

    /**
     * ProblemDetail에 추적 ID를 추가합니다(가능한 경우).
     * 추적 시스템과 통합하려면 오버라이드하세요.
     */
    protected open fun addTraceId(
        problemDetail: ProblemDetail,
        request: WebRequest,
    ) {
        // 하위 클래스에서 MDC 또는 요청 헤더로부터 추적 ID를 추가하려면 오버라이드
        // 예시: MDC.get("traceId")?.let { problemDetail.setProperty("traceId", it) }
    }
}
