package com.template.user.application.port.input

import com.template.common.result.Result
import com.template.core.application.port.input.Command
import com.template.core.application.port.input.UseCase
import com.template.user.domain.error.AuthError
import com.template.user.domain.vo.UserId

/**
 * 로그아웃 커맨드.
 */
data class LogoutCommand(
    val userId: UserId,
    val refreshToken: String? = null,
    val allDevices: Boolean = false,
) : Command

/**
 * 로그아웃 유스케이스.
 *
 * 단일 디바이스 로그아웃 또는 전체 디바이스 로그아웃을 수행합니다.
 * - refreshToken 제공 시: 해당 토큰만 폐기
 * - allDevices = true: 사용자의 모든 Refresh Token 폐기
 */
interface LogoutUseCase : UseCase<LogoutCommand, Result<Unit, AuthError>>
