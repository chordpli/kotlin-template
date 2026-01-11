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
@Tag(name = "Users", description = "사용자 쿼리 작업")
class UserQueryController(
    private val getUserByIdUseCase: GetUserByIdUseCase,
    private val getUsersUseCase: GetUsersUseCase,
) : VersionedController {
    override val apiVersion: SupportedApiVersion = SupportedApiVersion.V1

    @GetMapping("/me")
    @Operation(summary = "현재 사용자 프로필 조회")
    fun getMyProfile(
        @CurrentUserId userId: Long,
    ): ResponseEntity<Any> =
        getUserByIdUseCase
            .execute(GetUserByIdQuery(userId))
            .toResponseEntity { UserResponse.from(it) }

    @GetMapping("/{id}")
    @Operation(summary = "ID로 사용자 조회")
    fun getUser(
        @Parameter(description = "사용자 ID (TSID)") @PathVariable id: Long,
    ): ResponseEntity<Any> =
        getUserByIdUseCase
            .execute(GetUserByIdQuery(id))
            .toResponseEntity { UserResponse.from(it) }

    @GetMapping
    @Operation(summary = "커서 기반 페이지네이션으로 전체 사용자 조회")
    fun getUsers(
        @Parameter(description = "시작 위치 커서 (TSID)") @RequestParam(required = false) cursor: Long?,
        @Parameter(description = "반환할 최대 항목 수") @RequestParam(defaultValue = "20") limit: Int,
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
