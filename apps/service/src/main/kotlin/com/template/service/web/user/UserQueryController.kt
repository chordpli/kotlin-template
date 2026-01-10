package com.template.service.web.user

import com.template.common.pagination.CursorPageResponse
import com.template.common.pagination.CursorRequest
import com.template.common.security.CurrentUserId
import com.template.common.web.version.ApiVersionPaths
import com.template.common.web.version.SupportedApiVersion
import com.template.common.web.version.VersionedController
import com.template.service.web.user.toResponseEntity
import com.template.user.application.dto.UserResponse
import com.template.user.application.port.input.GetUserByIdQuery
import com.template.user.application.port.input.GetUserByIdUseCase
import com.template.user.application.port.input.GetUsersQuery
import com.template.user.application.port.input.GetUsersUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * 사용자 쿼리 작업을 위한 REST 컨트롤러 (CQRS - 쿼리 측면).
 *
 * 사용자에 대한 모든 읽기 전용 작업을 처리합니다.
 * CQRS 패턴에 따라 명령 작업과 분리되어 있습니다.
 */
@RestController
@RequestMapping(ApiVersionPaths.V1 + "/users")
@Tag(name = "Users", description = "User query operations")
class UserQueryController(
    private val getUserByIdUseCase: GetUserByIdUseCase,
    private val getUsersUseCase: GetUsersUseCase,
) : VersionedController {
    override val apiVersion: SupportedApiVersion = SupportedApiVersion.V1

    @GetMapping("/me")
    @Operation(summary = "Get current user's profile")
    fun getMyProfile(
        @CurrentUserId userId: Long,
    ): ResponseEntity<Any> =
        getUserByIdUseCase
            .execute(GetUserByIdQuery(userId))
            .toResponseEntity { UserResponse.from(it) }

    @GetMapping("/{id}")
    @Operation(summary = "Get user by ID")
    fun getUser(
        @Parameter(description = "User ID (TSID)") @PathVariable id: Long,
    ): ResponseEntity<Any> =
        getUserByIdUseCase
            .execute(GetUserByIdQuery(id))
            .toResponseEntity { UserResponse.from(it) }

    @GetMapping
    @Operation(summary = "Get all users with cursor-based pagination")
    fun getUsers(
        @Parameter(description = "Cursor (TSID) to start after") @RequestParam(required = false) cursor: Long?,
        @Parameter(description = "Maximum number of items to return") @RequestParam(defaultValue = "20") limit: Int,
    ): ResponseEntity<Any> =
        getUsersUseCase
            .execute(GetUsersQuery(cursor, limit))
            .toResponseEntity { page ->
                CursorPageResponse.from(
                    page = page,
                    request = CursorRequest(cursor, limit),
                    mapper = { UserResponse.from(it) },
                )
            }
}
