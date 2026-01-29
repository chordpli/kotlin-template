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
import com.template.user.application.dto.UserResult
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
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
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
@Tag(name = "Admin Users", description = "관리자 사용자 관리")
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
    @Operation(summary = "전체 사용자 목록 조회 (관리자)")
    @Suppress("UnusedParameter") // 상태 필터링 구현 예정
    fun listUsers(
        @Parameter(description = "페이지네이션 커서") @RequestParam(required = false) cursor: Long?,
        @Parameter(description = "페이지 크기") @RequestParam(defaultValue = "50") limit: Int,
        @Parameter(description = "상태 필터") @RequestParam(required = false) status: String?,
    ): CursorPageResponse<AdminUserResponse> =
        getUsersUseCase.execute(GetUsersQuery(cursor, limit)).getOrThrow().let { page ->
            CursorPageResponse.from(
                page = page,
                request = CursorRequest(cursor, limit),
                mapper = { AdminUserResponse.from(UserResult.from(it)) },
            )
        }

    @GetMapping("/{id}")
    @Operation(summary = "사용자 상세 조회 (관리자)")
    fun getUser(
        @Parameter(description = "사용자 ID") @PathVariable id: Long,
    ): AdminUserResponse =
        getUserByIdUseCase.execute(GetUserByIdQuery(id)).getOrThrow().let { user ->
            AdminUserResponse.from(UserResult.from(user))
        }

    @PostMapping("/{id}/activate")
    @Operation(summary = "사용자 강제 활성화 (관리자)")
    fun forceActivate(
        @CurrentUserId adminId: Long,
        @PathVariable id: Long,
    ): AdminUserResponse =
        activateUserUseCase.execute(ActivateUserCommand(id)).getOrThrow().let { user ->
            auditEventPublisher.publishUserAction(
                action = AuditAction.ACTIVATE,
                userId = id,
                performedBy = adminId,
                details = "관리자에 의해 강제 활성화됨",
            )
            AdminUserResponse.from(UserResult.from(user))
        }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "사용자 강제 비활성화 (관리자)")
    fun forceDeactivate(
        @CurrentUserId adminId: Long,
        @PathVariable id: Long,
    ): AdminUserResponse =
        deactivateUserUseCase.execute(DeactivateUserCommand(id)).getOrThrow().let { user ->
            auditEventPublisher.publishUserAction(
                action = AuditAction.DEACTIVATE,
                userId = id,
                performedBy = adminId,
                details = "관리자에 의해 강제 비활성화됨",
            )
            AdminUserResponse.from(UserResult.from(user))
        }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "사용자 삭제 (관리자)")
    fun deleteUser(
        @CurrentUserId adminId: Long,
        @PathVariable id: Long,
    ) {
        auditEventPublisher.publishUserAction(
            action = AuditAction.DELETE,
            userId = id,
            performedBy = adminId,
            details = "관리자에 의해 삭제됨",
        )
        deleteUserUseCase.execute(DeleteUserCommand(id)).getOrThrow()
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
        fun from(user: UserResult): AdminUserResponse =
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
