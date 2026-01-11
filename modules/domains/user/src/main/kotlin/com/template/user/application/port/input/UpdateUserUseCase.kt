package com.template.user.application.port.input

import com.template.common.result.Result
import com.template.core.application.port.input.Command
import com.template.core.application.port.input.UseCase
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User

/**
 * 사용자 프로필을 업데이트하기 위한 커맨드.
 */
data class UpdateUserCommand(
    val userId: Long,
    val firstName: String,
    val lastName: String,
) : Command {
    init {
        require(userId > 0) { "User ID must be positive" }
        require(firstName.isNotBlank()) { "First name is required" }
        require(lastName.isNotBlank()) { "Last name is required" }
    }
}

/**
 * 사용자 이메일을 변경하기 위한 커맨드.
 */
data class ChangeUserEmailCommand(
    val userId: Long,
    val newEmail: String,
) : Command {
    init {
        require(userId > 0) { "User ID must be positive" }
        require(newEmail.isNotBlank()) { "Email is required" }
    }
}

/**
 * 사용자를 활성화하기 위한 커맨드.
 */
data class ActivateUserCommand(
    val userId: Long,
) : Command {
    init {
        require(userId > 0) { "User ID must be positive" }
    }
}

/**
 * 사용자를 비활성화하기 위한 커맨드.
 */
data class DeactivateUserCommand(
    val userId: Long,
) : Command {
    init {
        require(userId > 0) { "User ID must be positive" }
    }
}

/**
 * 사용자를 삭제하기 위한 커맨드.
 */
data class DeleteUserCommand(
    val userId: Long,
) : Command {
    init {
        require(userId > 0) { "User ID must be positive" }
    }
}

/**
 * 사용자 프로필을 업데이트하는 유스케이스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 업데이트된 사용자
 * - 실패: 사용자 찾을 수 없음, 유효성 검사 에러
 */
interface UpdateUserUseCase : UseCase<UpdateUserCommand, Result<User, UserError>>

/**
 * 사용자 이메일을 변경하는 유스케이스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 이메일이 변경된 사용자
 * - 실패: 사용자 찾을 수 없음, 이메일 중복
 */
interface ChangeUserEmailUseCase : UseCase<ChangeUserEmailCommand, Result<User, UserError>>

/**
 * 사용자를 활성화하는 유스케이스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 활성화된 사용자
 * - 실패: 사용자 찾을 수 없음, 잘못된 상태 전이
 */
interface ActivateUserUseCase : UseCase<ActivateUserCommand, Result<User, UserError>>

/**
 * 사용자를 비활성화하는 유스케이스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 비활성화된 사용자
 * - 실패: 사용자 찾을 수 없음, 잘못된 상태 전이
 */
interface DeactivateUserUseCase : UseCase<DeactivateUserCommand, Result<User, UserError>>

/**
 * 사용자를 삭제하는 유스케이스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: Unit
 * - 실패: 사용자 찾을 수 없음, 허용되지 않는 작업
 */
interface DeleteUserUseCase : UseCase<DeleteUserCommand, Result<Unit, UserError>>
