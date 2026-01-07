package com.template.user.adapter.input.web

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
import com.template.user.application.port.input.GetUserByIdQuery
import com.template.user.application.port.input.GetUserByIdUseCase
import com.template.user.application.port.input.GetUsersQuery
import com.template.user.application.port.input.GetUsersUseCase
import com.template.user.application.port.input.UpdateUserCommand
import com.template.user.application.port.input.UpdateUserUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * REST controller for User operations.
 *
 * This is an input adapter that translates HTTP requests to use case commands/queries.
 */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "User management operations")
class UserController(
    private val createUserUseCase: CreateUserUseCase,
    private val getUserByIdUseCase: GetUserByIdUseCase,
    private val getUsersUseCase: GetUsersUseCase,
    private val updateUserUseCase: UpdateUserUseCase,
    private val changeUserEmailUseCase: ChangeUserEmailUseCase,
    private val activateUserUseCase: ActivateUserUseCase,
    private val deactivateUserUseCase: DeactivateUserUseCase,
    private val deleteUserUseCase: DeleteUserUseCase,
) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new user")
    fun createUser(
        @Valid @RequestBody request: CreateUserRequest,
    ): UserResponse {
        val user = createUserUseCase.execute(
            CreateUserCommand(
                email = request.email,
                firstName = request.firstName,
                lastName = request.lastName,
            ),
        )
        return UserResponse.from(user)
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user by ID")
    fun getUser(
        @Parameter(description = "User ID") @PathVariable id: UUID,
    ): ResponseEntity<UserResponse> {
        val user = getUserByIdUseCase.execute(GetUserByIdQuery(id))
        return if (user != null) {
            ResponseEntity.ok(UserResponse.from(user))
        } else {
            ResponseEntity.notFound().build()
        }
    }

    @GetMapping
    @Operation(summary = "Get all users")
    fun getUsers(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): List<UserResponse> {
        val users = getUsersUseCase.execute(GetUsersQuery(page, size))
        return users.map { UserResponse.from(it) }
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update user profile")
    fun updateUser(
        @PathVariable id: UUID,
        @Valid @RequestBody request: UpdateUserRequest,
    ): UserResponse {
        val user = updateUserUseCase.execute(
            UpdateUserCommand(
                userId = id,
                firstName = request.firstName,
                lastName = request.lastName,
            ),
        )
        return UserResponse.from(user)
    }

    @PatchMapping("/{id}/email")
    @Operation(summary = "Change user email")
    fun changeEmail(
        @PathVariable id: UUID,
        @Valid @RequestBody request: ChangeEmailRequest,
    ): UserResponse {
        val user = changeUserEmailUseCase.execute(
            ChangeUserEmailCommand(
                userId = id,
                newEmail = request.email,
            ),
        )
        return UserResponse.from(user)
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Activate user account")
    fun activateUser(@PathVariable id: UUID): UserResponse {
        val user = activateUserUseCase.execute(ActivateUserCommand(id))
        return UserResponse.from(user)
    }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Deactivate user account")
    fun deactivateUser(@PathVariable id: UUID): UserResponse {
        val user = deactivateUserUseCase.execute(DeactivateUserCommand(id))
        return UserResponse.from(user)
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete user")
    fun deleteUser(@PathVariable id: UUID) {
        deleteUserUseCase.execute(DeleteUserCommand(id))
    }
}
