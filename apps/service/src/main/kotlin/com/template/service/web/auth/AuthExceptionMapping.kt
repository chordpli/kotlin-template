package com.template.service.web.auth

import com.template.common.exception.ForbiddenException
import com.template.common.exception.UnauthorizedException
import com.template.common.result.Result
import com.template.user.domain.error.AuthError

/**
 * Result 타입의 값을 가져오거나, 실패 시 AuthError를 적절한 예외로 변환하여 던집니다.
 * 이 예외들은 GlobalExceptionHandler에 의해 처리됩니다.
 */
fun <T> Result<T, AuthError>.getOrThrow(): T =
    when (this) {
        is Result.Success -> value
        is Result.Failure -> throw error.toException()
    }

/**
 * AuthError를 적절한 RuntimeException으로 변환합니다.
 */
private fun AuthError.toException(): RuntimeException =
    when (this) {
        is AuthError.InvalidCredentials -> UnauthorizedException(message)
        is AuthError.AccountLocked -> UnauthorizedException(message)
        is AuthError.LoginNotAllowed -> UnauthorizedException(message)
        is AuthError.TokenExpired -> UnauthorizedException(message)
        is AuthError.InvalidToken -> UnauthorizedException(message)
        is AuthError.RefreshTokenNotFound -> UnauthorizedException(message)
        is AuthError.RefreshTokenExpired -> UnauthorizedException(message)
        is AuthError.WeakPassword -> UnauthorizedException(message)
        is AuthError.AccessDenied -> ForbiddenException(message)
    }
