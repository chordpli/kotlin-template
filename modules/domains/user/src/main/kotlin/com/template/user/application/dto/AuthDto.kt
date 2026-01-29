package com.template.user.application.dto

/**
 * 로그인 요청 DTO.
 */
data class LoginRequest(
    val email: String,
    val password: String,
    val deviceInfo: String? = null,
)

/**
 * 토큰 갱신 요청 DTO.
 */
data class RefreshTokenRequest(
    val refreshToken: String,
)

/**
 * 로그아웃 요청 DTO.
 */
data class LogoutRequest(
    val refreshToken: String? = null,
    val allDevices: Boolean = false,
)

/**
 * 토큰 응답 DTO.
 */
data class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresIn: Long,
    val refreshTokenExpiresIn: Long,
    val tokenType: String = "Bearer",
)
