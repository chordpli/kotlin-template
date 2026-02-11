package com.template.service.web.user

import com.template.common.pagination.CursorPageResponse
import com.template.common.pagination.CursorRequest
import com.template.common.web.version.ApiVersionPaths
import com.template.common.web.version.SupportedApiVersion
import com.template.common.web.version.VersionedController
import com.template.service.web.user.dto.UserResponse
import com.template.user.application.port.input.GetUserByIdQuery
import com.template.user.application.port.input.GetUserByIdUseCase
import com.template.user.application.port.input.GetUsersQuery
import com.template.user.application.port.input.GetUsersUseCase
import com.template.user.domain.vo.UserStatus
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

/**
 * 사용자 쿼리 작업을 위한 REST 컨트롤러 (CQRS - 쿼리 측면).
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
    @Operation(summary = "내 정보 조회 (Mock)", description = "현재 로그인한 사용자의 정보를 조회합니다.")
    fun getMyProfile(): UserResponse {
        // Mock 응답
        return UserResponse(
            id = 438792157348929536L,
            email = "user@example.com",
            firstName = "길동",
            lastName = "홍",
            fullName = "홍길동",
            status = UserStatus.ACTIVE,
            lastLoginAt = null,
            createdAt = Instant.now(),
        )
    }

    @GetMapping("/{id}")
    @Operation(summary = "ID로 사용자 조회")
    fun getUser(
        @Parameter(description = "사용자 ID (TSID)") @PathVariable id: Long,
    ): UserResponse =
        getUserByIdUseCase
            .execute(GetUserByIdQuery(id))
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

    @GetMapping
    @Operation(summary = "커서 기반 페이지네이션으로 전체 사용자 조회")
    fun getUsers(
        @Parameter(description = "시작 위치 커서 (TSID)") @RequestParam(required = false) cursor: Long?,
        @Parameter(description = "반환할 최대 항목 수") @RequestParam(defaultValue = "20") limit: Int,
    ): CursorPageResponse<UserResponse> =
        getUsersUseCase
            .execute(GetUsersQuery(cursor, limit))
            .getOrThrow()
            .let { page ->
                CursorPageResponse.from(
                    page = page,
                    request = CursorRequest(cursor, limit),
                    mapper = {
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
                    },
                )
            }
}
