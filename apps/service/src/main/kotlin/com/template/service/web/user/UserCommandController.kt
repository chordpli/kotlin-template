package com.template.service.web.user

import com.template.common.security.CurrentUserId
import com.template.common.web.version.ApiVersionPaths
import com.template.common.web.version.SupportedApiVersion
import com.template.common.web.version.VersionedController
import com.template.service.web.user.toNoContentResponse
import com.template.service.web.user.toResponseEntity
import com.template.user.application.dto.ChangeEmailRequest
import com.template.user.application.dto.CreateUserRequest
import com.template.user.application.dto.UpdateUserRequest
import com.template.user.application.dto.UserResponse
import com.template.user.application.port.input.ActivateUserCommand
import com.template.user.application.port.input.ActivateUserUseCase
import com.template.user.application.port.input.ChangeUserEmailCommand
import com.template.user.application.port.input.ChangeUserEmailUseCase
import com.template.user.application.port.input.CreateUserCommand
import com.template.user.application.port.input.CreateUserUseCase
import com.template.user.application.port.input.DeactivateUserCommand
import com.template.user.application.port.input.DeactivateUserUseCase
import com.template.user.application.port.input.DeleteUserCommand
import com.template.user.application.port.input.DeleteUserUseCase
import com.template.user.application.port.input.UpdateUserCommand
import com.template.user.application.port.input.UpdateUserUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * 사용자 명령 작업을 위한 REST 컨트롤러 (CQRS - 명령 측면).
 *
 * 다음을 포함한 모든 사용자 쓰기 작업을 처리합니다:
 * - 생성, 수정, 삭제
 * - 상태 변경 (활성화, 비활성화)
 * - 프로필 업데이트 (이메일 변경)
 *
 * RFC 7807 ProblemDetail 응답을 통한 명시적 오류 처리를 위해 Result 타입을 사용합니다.
 * CQRS 패턴에 따라 쿼리 작업과 분리되어 있습니다.
 */
@RestController
@RequestMapping(ApiVersionPaths.V1 + "/users")
@Tag(name = "Users", description = "User command operations")
class UserCommandController(
    private val createUserUseCase: CreateUserUseCase,
    private val updateUserUseCase: UpdateUserUseCase,
    private val changeUserEmailUseCase: ChangeUserEmailUseCase,
    private val activateUserUseCase: ActivateUserUseCase,
    private val deactivateUserUseCase: DeactivateUserUseCase,
    private val deleteUserUseCase: DeleteUserUseCase,
) : VersionedController {
    override val apiVersion: SupportedApiVersion = SupportedApiVersion.V1

    @PostMapping
    @Operation(summary = "Create a new user")
    fun createUser(
        @Valid @RequestBody request: CreateUserRequest,
    ): ResponseEntity<Any> =
        createUserUseCase
            .execute(
                CreateUserCommand(
                    email = request.email,
                    firstName = request.firstName,
                    lastName = request.lastName,
                ),
            ).toResponseEntity(HttpStatus.CREATED) { UserResponse.from(it) }

    // ========== /me 엔드포인트 (현재 사용자 작업) ==========

    @PutMapping("/me")
    @Operation(summary = "Update current user's profile")
    fun updateMyProfile(
        @CurrentUserId userId: Long,
        @Valid @RequestBody request: UpdateUserRequest,
    ): ResponseEntity<Any> =
        updateUserUseCase
            .execute(
                UpdateUserCommand(
                    userId = userId,
                    firstName = request.firstName,
                    lastName = request.lastName,
                ),
            ).toResponseEntity { UserResponse.from(it) }

    @PatchMapping("/me/email")
    @Operation(summary = "Change current user's email")
    fun changeMyEmail(
        @CurrentUserId userId: Long,
        @Valid @RequestBody request: ChangeEmailRequest,
    ): ResponseEntity<Any> =
        changeUserEmailUseCase
            .execute(
                ChangeUserEmailCommand(
                    userId = userId,
                    newEmail = request.email,
                ),
            ).toResponseEntity { UserResponse.from(it) }

    @DeleteMapping("/me")
    @Operation(summary = "Delete current user's account")
    fun deleteMyAccount(
        @CurrentUserId userId: Long,
    ): ResponseEntity<Any> =
        deleteUserUseCase
            .execute(DeleteUserCommand(userId))
            .toNoContentResponse()

    // ========== 관리자 엔드포인트 (사용자 ID 기반) ==========

    @PutMapping("/{id}")
    @Operation(summary = "Update user profile")
    fun updateUser(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateUserRequest,
    ): ResponseEntity<Any> =
        updateUserUseCase
            .execute(
                UpdateUserCommand(
                    userId = id,
                    firstName = request.firstName,
                    lastName = request.lastName,
                ),
            ).toResponseEntity { UserResponse.from(it) }

    @PatchMapping("/{id}/email")
    @Operation(summary = "Change user email")
    fun changeEmail(
        @PathVariable id: Long,
        @Valid @RequestBody request: ChangeEmailRequest,
    ): ResponseEntity<Any> =
        changeUserEmailUseCase
            .execute(
                ChangeUserEmailCommand(
                    userId = id,
                    newEmail = request.email,
                ),
            ).toResponseEntity { UserResponse.from(it) }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Activate user account")
    fun activateUser(
        @PathVariable id: Long,
    ): ResponseEntity<Any> =
        activateUserUseCase
            .execute(ActivateUserCommand(id))
            .toResponseEntity { UserResponse.from(it) }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Deactivate user account")
    fun deactivateUser(
        @PathVariable id: Long,
    ): ResponseEntity<Any> =
        deactivateUserUseCase
            .execute(DeactivateUserCommand(id))
            .toResponseEntity { UserResponse.from(it) }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete user")
    fun deleteUser(
        @PathVariable id: Long,
    ): ResponseEntity<Any> =
        deleteUserUseCase
            .execute(DeleteUserCommand(id))
            .toNoContentResponse()
}
