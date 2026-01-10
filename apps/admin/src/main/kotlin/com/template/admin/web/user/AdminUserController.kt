package com.template.admin.web.user

import com.template.admin.web.user.toNoContentResponse
import com.template.admin.web.user.toResponseEntity
import com.template.common.audit.AuditAction
import com.template.common.audit.AuditEventPublisher
import com.template.common.pagination.CursorPageResponse
import com.template.common.pagination.CursorRequest
import com.template.common.security.CurrentUserId
import com.template.common.web.version.AdminController
import com.template.common.web.version.ApiVersionPaths
import com.template.common.web.version.SupportedApiVersion
import com.template.user.application.dto.UserResponse
import com.template.user.application.port.input.ActivateUserCommand
import com.template.user.application.port.input.ActivateUserUseCase
import com.template.user.application.port.input.DeactivateUserCommand
import com.template.user.application.port.input.DeactivateUserUseCase
import com.template.user.application.port.input.DeleteUserCommand
import com.template.user.application.port.input.DeleteUserUseCase
import com.template.user.application.port.input.GetUserByIdQuery
import com.template.user.application.port.input.GetUserByIdUseCase
import com.template.user.application.port.input.GetUsersQuery
import com.template.user.application.port.input.GetUsersUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * 관리자 사용자 컨트롤러
 *
 * 사용자 관리를 위한 관리자 작업을 제공합니다.
 * 시스템 관리자에게 상승된 권한을 제공합니다.
 *
 * Service API와의 주요 차이점:
 * - 사용자 생성 없음 (사용자는 서비스를 통해 등록)
 * - 비즈니스 규칙 검사 없이 강제 활성화/비활성화
 * - 대량 작업 지원
 * - 모든 작업에 대해 이벤트를 통한 감사 로깅
 */
@RestController
@RequestMapping(ApiVersionPaths.ADMIN_V1 + "/users")
@Tag(name = "Admin Users", description = "Administrative user management")
class AdminUserController(
    private val getUserByIdUseCase: GetUserByIdUseCase,
    private val getUsersUseCase: GetUsersUseCase,
    private val activateUserUseCase: ActivateUserUseCase,
    private val deactivateUserUseCase: DeactivateUserUseCase,
    private val deleteUserUseCase: DeleteUserUseCase,
    private val auditEventPublisher: AuditEventPublisher,
) : AdminController {
    override val apiVersion: SupportedApiVersion = SupportedApiVersion.V1

    @GetMapping
    @Operation(summary = "List all users (Admin)")
    @Suppress("UnusedParameter") // Status filtering to be implemented
    fun listUsers(
        @Parameter(description = "Cursor for pagination") @RequestParam(required = false) cursor: Long?,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "50") limit: Int,
        @Parameter(description = "Filter by status") @RequestParam(required = false) status: String?,
    ): ResponseEntity<Any> =
        getUsersUseCase.execute(GetUsersQuery(cursor, limit)).toResponseEntity { page ->
            CursorPageResponse.from(
                page = page,
                request = CursorRequest(cursor, limit),
                mapper = { AdminUserResponse.from(UserResponse.from(it)) },
            )
        }

    @GetMapping("/{id}")
    @Operation(summary = "Get user details (Admin)")
    fun getUser(
        @Parameter(description = "User ID") @PathVariable id: Long,
    ): ResponseEntity<Any> =
        getUserByIdUseCase.execute(GetUserByIdQuery(id)).toResponseEntity { user ->
            AdminUserResponse.from(UserResponse.from(user))
        }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Force activate user (Admin)")
    fun forceActivate(
        @CurrentUserId adminId: Long,
        @PathVariable id: Long,
    ): ResponseEntity<Any> =
        activateUserUseCase.execute(ActivateUserCommand(id)).toResponseEntity { user ->
            auditEventPublisher.publishUserAction(
                action = AuditAction.ACTIVATE,
                userId = id,
                performedBy = adminId,
                details = "Force activated by admin",
            )
            AdminUserResponse.from(UserResponse.from(user))
        }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Force deactivate user (Admin)")
    fun forceDeactivate(
        @CurrentUserId adminId: Long,
        @PathVariable id: Long,
    ): ResponseEntity<Any> =
        deactivateUserUseCase.execute(DeactivateUserCommand(id)).toResponseEntity { user ->
            auditEventPublisher.publishUserAction(
                action = AuditAction.DEACTIVATE,
                userId = id,
                performedBy = adminId,
                details = "Force deactivated by admin",
            )
            AdminUserResponse.from(UserResponse.from(user))
        }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete user (Admin)")
    fun deleteUser(
        @CurrentUserId adminId: Long,
        @PathVariable id: Long,
    ): ResponseEntity<Any> {
        auditEventPublisher.publishUserAction(
            action = AuditAction.DELETE,
            userId = id,
            performedBy = adminId,
            details = "Deleted by admin",
        )
        return deleteUserUseCase.execute(DeleteUserCommand(id)).toNoContentResponse()
    }
}

/**
 * 추가 메타데이터가 포함된 관리자 전용 사용자 응답
 */
data class AdminUserResponse(
    val id: Long,
    val email: String,
    val firstName: String,
    val lastName: String,
    val fullName: String,
    val status: String,
    val lastLoginAt: java.time.Instant?,
    val createdAt: java.time.Instant,
    // 관리자 전용 필드
    val canBeActivated: Boolean,
    val canBeDeactivated: Boolean,
) {
    companion object {
        fun from(user: UserResponse): AdminUserResponse =
            AdminUserResponse(
                id = user.id,
                email = user.email,
                firstName = user.firstName,
                lastName = user.lastName,
                fullName = user.fullName,
                status = user.status.name,
                lastLoginAt = user.lastLoginAt,
                createdAt = user.createdAt,
                canBeActivated = user.status.name != "ACTIVE",
                canBeDeactivated = user.status.name == "ACTIVE",
            )
    }
}
