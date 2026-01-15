package com.template.admin.web

import com.template.common.web.DefaultGlobalExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/**
 * Admin 애플리케이션을 위한 전역 예외 핸들러입니다.
 *
 * 공통 DefaultGlobalExceptionHandler를 상속하며 필요한 경우
 * 애플리케이션별 예외 처리를 추가합니다.
 */
@RestControllerAdvice
class GlobalExceptionHandler : DefaultGlobalExceptionHandler() {
    // 필요에 따라 애플리케이션별 예외 핸들러를 여기에 추가하세요
}
