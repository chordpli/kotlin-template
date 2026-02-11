package com.template.user.domain.error

import com.template.common.error.DomainError
import com.template.user.domain.vo.UserId
import java.time.Instant

/**
 * 인증 도메인 에러의 봉인된 계층 구조.
 *
 * User Enumeration 방지를 위해 InvalidCredentials는
 * 이메일 없음 / 비밀번호 틀림을 구분하지 않습니다.
 */
sealed interface AuthError : DomainError {
    /**
     * 이메일 또는 비밀번호가 올바르지 않음.
     * User Enumeration 방지를 위해 동일한 메시지를 사용합니다.
     */
    data object InvalidCredentials : AuthError {
        override val code: String = "AUTH_INVALID_CREDENTIALS"
        override val message: String = "Invalid email or password"
    }

    /**
     * 로그인 시도 초과로 계정이 잠김.
     */
    data class AccountLocked(
        val userId: UserId,
        val lockedUntil: Instant,
    ) : AuthError {
        override val code: String = "AUTH_ACCOUNT_LOCKED"
        override val message: String = "Account is locked until $lockedUntil"
    }

    /**
     * 현재 사용자 상태에서 로그인 불가.
     */
    data class LoginNotAllowed(
        val reason: String,
    ) : AuthError {
        override val code: String = "AUTH_LOGIN_NOT_ALLOWED"
        override val message: String = "Login not allowed: $reason"
    }

    /**
     * Access Token이 만료됨.
     */
    data object TokenExpired : AuthError {
        override val code: String = "AUTH_TOKEN_EXPIRED"
        override val message: String = "Token has expired"
    }

    /**
     * 토큰 서명이 유효하지 않음.
     */
    data object InvalidToken : AuthError {
        override val code: String = "AUTH_INVALID_TOKEN"
        override val message: String = "Invalid token"
    }

    /**
     * Refresh Token을 찾을 수 없음 (만료 또는 폐기됨).
     */
    data object RefreshTokenNotFound : AuthError {
        override val code: String = "AUTH_REFRESH_TOKEN_NOT_FOUND"
        override val message: String = "Refresh token not found or expired"
    }

    /**
     * Refresh Token이 만료됨.
     */
    data object RefreshTokenExpired : AuthError {
        override val code: String = "AUTH_REFRESH_TOKEN_EXPIRED"
        override val message: String = "Refresh token has expired"
    }

    /**
     * 비밀번호 복잡도 미충족.
     */
    data class WeakPassword(
        val reason: String,
    ) : AuthError {
        override val code: String = "AUTH_WEAK_PASSWORD"
        override val message: String = "Password does not meet requirements: $reason"
    }

    /**
     * 권한 부족.
     */
    data class AccessDenied(
        val resource: String,
    ) : AuthError {
        override val code: String = "AUTH_ACCESS_DENIED"
        override val message: String = "Access denied to resource: $resource"
    }
}
