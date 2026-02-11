package com.template.service.web.user

import com.template.common.security.CurrentUserId
import com.template.common.web.version.ApiVersionPaths
import com.template.common.web.version.SupportedApiVersion
import com.template.common.web.version.VersionedController
import com.template.service.web.user.dto.ChangeEmailRequest
import com.template.service.web.user.dto.CreateUserRequest
import com.template.service.web.user.dto.UpdateUserRequest
import com.template.service.web.user.dto.UserResponse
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
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

/**
 * 사용자 명령 작업을 위한 REST 컨트롤러 (CQRS - 명령 측면).
 */
@RestController
@RequestMapping(ApiVersionPaths.V1 + "/users")
@Tag(name = "Users", description = "사용자 명령 작업")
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
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "새 사용자 생성")
    fun createUser(
        @Valid @RequestBody request: CreateUserRequest,
    ): UserResponse =
        createUserUseCase
            .execute(
                CreateUserCommand(
                    email = request.email,
                    password = request.password,
                    firstName = request.firstName,
                    lastName = request.lastName,
                ),
            ).getOrThrow()
            .let {
                UserResponse(
                    id = it.id.value,
                    email = it.email.value,
                    firstName = it.name.firstName,
                    lastName = it.name.lastName,
                    fullName = it.name.fullName,
                    status = it.status,
                    lastLoginAt = it.lastLoginAt,
                    createdAt = it.createdAt,
                )
            }

    @PutMapping("/me")
    @Operation(summary = "현재 사용자 프로필 수정")
    fun updateMyProfile(
        @CurrentUserId userId: Long,
        @Valid @RequestBody request: UpdateUserRequest,
    ): UserResponse =
        updateUserUseCase
            .execute(
                UpdateUserCommand(
                    userId = userId,
                    firstName = request.firstName,
                    lastName = request.lastName,
                ),
            ).getOrThrow()
            .let {
                UserResponse(
                    id = it.id.value,
                    email = it.email.value,
                    firstName = it.name.firstName,
                    lastName = it.name.lastName,
                    fullName = it.name.fullName,
                    status = it.status,
                    lastLoginAt = it.lastLoginAt,
                    createdAt = it.createdAt,
                )
            }

    @PatchMapping("/me/email")
    @Operation(summary = "현재 사용자 이메일 변경")
    fun changeMyEmail(
        @CurrentUserId userId: Long,
        @Valid @RequestBody request: ChangeEmailRequest,
    ): UserResponse =
        changeUserEmailUseCase
            .execute(
                ChangeUserEmailCommand(
                    userId = userId,
                    newEmail = request.email,
                ),
            ).getOrThrow()
            .let {
                UserResponse(
                    id = it.id.value,
                    email = it.email.value,
                    firstName = it.name.firstName,
                    lastName = it.name.lastName,
                    fullName = it.name.fullName,
                    status = it.status,
                    lastLoginAt = it.lastLoginAt,
                    createdAt = it.createdAt,
                )
            }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "현재 사용자 계정 삭제")
    fun deleteMyAccount(
        @CurrentUserId userId: Long,
    ) {
        deleteUserUseCase
            .execute(DeleteUserCommand(userId))
            .getOrThrow()
    }

    @PutMapping("/{id}")
    @Operation(summary = "사용자 프로필 수정")
    fun updateUser(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateUserRequest,
    ): UserResponse =
        updateUserUseCase
            .execute(
                UpdateUserCommand(
                    userId = id,
                    firstName = request.firstName,
                    lastName = request.lastName,
                ),
            ).getOrThrow()
            .let {
                UserResponse(
                    id = it.id.value,
                    email = it.email.value,
                    firstName = it.name.firstName,
                    lastName = it.name.lastName,
                    fullName = it.name.fullName,
                    status = it.status,
                    lastLoginAt = it.lastLoginAt,
                    createdAt = it.createdAt,
                )
            }

    @PatchMapping("/{id}/email")
    @Operation(summary = "사용자 이메일 변경")
    fun changeEmail(
        @PathVariable id: Long,
        @Valid @RequestBody request: ChangeEmailRequest,
    ): UserResponse =
        changeUserEmailUseCase
            .execute(
                ChangeUserEmailCommand(
                    userId = id,
                    newEmail = request.email,
                ),
            ).getOrThrow()
            .let {
                UserResponse(
                    id = it.id.value,
                    email = it.email.value,
                    firstName = it.name.firstName,
                    lastName = it.name.lastName,
                    fullName = it.name.fullName,
                    status = it.status,
                    lastLoginAt = it.lastLoginAt,
                    createdAt = it.createdAt,
                )
            }

    @PostMapping("/{id}/activate")
    @Operation(summary = "사용자 계정 활성화")
    fun activateUser(
        @PathVariable id: Long,
    ): UserResponse =
        activateUserUseCase
            .execute(ActivateUserCommand(id))
            .getOrThrow()
            .let {
                UserResponse(
                    id = it.id.value,
                    email = it.email.value,
                    firstName = it.name.firstName,
                    lastName = it.name.lastName,
                    fullName = it.name.fullName,
                    status = it.status,
                    lastLoginAt = it.lastLoginAt,
                    createdAt = it.createdAt,
                )
            }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "사용자 계정 비활성화")
    fun deactivateUser(
        @PathVariable id: Long,
    ): UserResponse =
        deactivateUserUseCase
            .execute(DeactivateUserCommand(id))
            .getOrThrow()
            .let {
                UserResponse(
                    id = it.id.value,
                    email = it.email.value,
                    firstName = it.name.firstName,
                    lastName = it.name.lastName,
                    fullName = it.name.fullName,
                    status = it.status,
                    lastLoginAt = it.lastLoginAt,
                    createdAt = it.createdAt,
                )
            }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "사용자 삭제")
    fun deleteUser(
        @PathVariable id: Long,
    ) {
        deleteUserUseCase
            .execute(DeleteUserCommand(id))
            .getOrThrow()
    }
}
