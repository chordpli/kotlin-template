package com.template.service.web

import com.template.common.web.DefaultGlobalExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/**
 * Service 애플리케이션을 위한 전역 예외 처리기.
 *
 * 공통 DefaultGlobalExceptionHandler를 확장하고
 * 필요시 애플리케이션 특정 예외 처리를 추가합니다.
 */
@RestControllerAdvice
class GlobalExceptionHandler : DefaultGlobalExceptionHandler() {
    // 필요시 애플리케이션 특정 예외 처리기를 여기에 추가
}
