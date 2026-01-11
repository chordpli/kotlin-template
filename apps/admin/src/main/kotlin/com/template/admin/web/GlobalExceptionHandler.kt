package com.template.admin.web

import com.template.common.exception.InvalidStateException
import com.template.common.web.DefaultGlobalExceptionHandler
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.WebRequest

/**
 * Admin 애플리케이션을 위한 전역 예외 핸들러입니다.
 *
 * 공통 DefaultGlobalExceptionHandler를 상속하며 필요한 경우
 * 애플리케이션별 예외 처리를 추가합니다.
 */
@RestControllerAdvice
class GlobalExceptionHandler : DefaultGlobalExceptionHandler() {
    /**
     * 추가 컨텍스트와 함께 잘못된 상태 전이 예외를 처리합니다.
     */
    @ExceptionHandler(InvalidStateException::class)
    fun onInvalidState(
        ex: InvalidStateException,
        @Suppress("UnusedParameter") request: WebRequest,
    ): ProblemDetail =
        createProblemDetail(
            status = HttpStatus.UNPROCESSABLE_ENTITY,
            type = "invalid-state-transition",
            title = "Invalid State Transition",
            detail = ex.message,
            errorCode = ex.errorCode,
        ).apply {
            ex.currentState?.let { setProperty("currentState", it) }
            ex.targetState?.let { setProperty("targetState", it) }
        }

    // 필요에 따라 애플리케이션별 예외 핸들러를 여기에 추가하세요
}
