package com.template.service.web.auth

import com.template.common.security.CurrentUserId
import com.template.common.web.version.ApiVersionPaths
import com.template.common.web.version.SupportedApiVersion
import com.template.common.web.version.VersionedController
import com.template.user.application.dto.LoginRequest
import com.template.user.application.dto.LogoutRequest
import com.template.user.application.dto.RefreshTokenRequest
import com.template.user.application.dto.TokenResponse
import com.template.user.application.port.input.AuthenticateCommand
import com.template.user.application.port.input.AuthenticateUseCase
import com.template.user.application.port.input.LogoutCommand
import com.template.user.application.port.input.LogoutUseCase
import com.template.user.application.port.input.RefreshTokenCommand
import com.template.user.application.port.input.RefreshTokenUseCase
import com.template.user.domain.vo.UserId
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
class AuthController(
    private val authenticateUseCase: AuthenticateUseCase,
    private val refreshTokenUseCase: RefreshTokenUseCase,
    private val logoutUseCase: LogoutUseCase,
) : VersionedController {
    override val apiVersion: SupportedApiVersion = SupportedApiVersion.V1

    @Operation(summary = "로그인", description = "이메일과 비밀번호로 로그인합니다.")
    @PostMapping("/login")
    fun login(
        @RequestBody request: LoginRequest,
    ): ResponseEntity<TokenResponse> {
        val response =
            authenticateUseCase
                .execute(
                    AuthenticateCommand(
                        email = request.email,
                        password = request.password,
                        deviceInfo = request.deviceInfo,
                    ),
                ).getOrThrow()
        return ResponseEntity.ok(response)
    }

    @Operation(summary = "토큰 갱신", description = "Refresh Token으로 새로운 토큰을 발급받습니다.")
    @PostMapping("/refresh")
    fun refresh(
        @RequestBody request: RefreshTokenRequest,
    ): ResponseEntity<TokenResponse> {
        val response =
            refreshTokenUseCase
                .execute(
                    RefreshTokenCommand(
                        refreshToken = request.refreshToken,
                    ),
                ).getOrThrow()
        return ResponseEntity.ok(response)
    }

    @Operation(summary = "로그아웃", description = "현재 세션을 종료합니다.")
    @PostMapping("/logout")
    fun logout(
        @CurrentUserId userId: Long,
        @RequestBody request: LogoutRequest,
    ): ResponseEntity<Unit> {
        logoutUseCase
            .execute(
                LogoutCommand(
                    userId = UserId.from(userId),
                    refreshToken = request.refreshToken,
                    allDevices = request.allDevices,
                ),
            ).getOrThrow()
        return ResponseEntity.noContent().build()
    }
}
