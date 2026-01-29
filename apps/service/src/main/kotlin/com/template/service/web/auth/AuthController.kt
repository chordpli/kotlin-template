package com.template.service.web.auth

import com.template.common.web.version.ApiVersionPaths
import com.template.common.web.version.SupportedApiVersion
import com.template.common.web.version.VersionedController
import com.template.user.application.dto.LoginRequest
import com.template.user.application.dto.LogoutRequest
import com.template.user.application.dto.RefreshTokenRequest
import com.template.user.application.dto.TokenResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(ApiVersionPaths.V1 + "/auth")
@Tag(name = "Auth", description = "인증 작업")
class AuthController : VersionedController {
    override val apiVersion: SupportedApiVersion = SupportedApiVersion.V1

    @Operation(summary = "로그인 (Mock)", description = "이메일과 비밀번호로 로그인합니다.")
    @PostMapping("/login")
    fun login(
        @RequestBody request: LoginRequest,
    ): ResponseEntity<Any> {
        // Mock 응답
        val response =
            TokenResponse(
                accessToken = "mock-access-token",
                refreshToken = "mock-refresh-token",
                accessTokenExpiresIn = 1800,
                refreshTokenExpiresIn = 1209600,
                tokenType = "Bearer",
            )
        return ResponseEntity.ok(response)
    }

    @Operation(summary = "토큰 갱신 (Mock)", description = "Refresh Token으로 새로운 토큰을 발급받습니다.")
    @PostMapping("/refresh")
    fun refresh(
        @RequestBody request: RefreshTokenRequest,
    ): ResponseEntity<Any> {
        // Mock 응답
        val response =
            TokenResponse(
                accessToken = "new-mock-access-token",
                refreshToken = "new-mock-refresh-token",
                accessTokenExpiresIn = 1800,
                refreshTokenExpiresIn = 1209600,
                tokenType = "Bearer",
            )
        return ResponseEntity.ok(response)
    }

    @Operation(summary = "로그아웃 (Mock)", description = "현재 세션을 종료합니다.")
    @PostMapping("/logout")
    fun logout(
        @RequestBody request: LogoutRequest,
    ): ResponseEntity<Any> {
        // Mock 응답
        return ResponseEntity.noContent().build()
    }
}

data class LoginRequest(
    val email: String,
    val password: String,
    val deviceInfo: String? = null
)

data class RefreshTokenRequest(
    val refreshToken: String
)

data class LogoutRequest(
    val refreshToken: String?,
    val allDevices: Boolean = false
)

data class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresIn: Long,
    val refreshTokenExpiresIn: Long,
    val tokenType: String = "Bearer"
)
