package com.template.admin.web.audit

import com.template.common.audit.AuditAction
import com.template.common.audit.AuditLog
import com.template.common.audit.AuditService
import com.template.common.web.version.AdminController
import com.template.common.web.version.ApiVersionPaths
import com.template.common.web.version.SupportedApiVersion
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

/**
 * 관리자 감사 로그 컨트롤러
 *
 * 감사 로그 조회를 위한 엔드포인트를 제공합니다.
 * 관리자만 접근 가능합니다.
 */
@RestController
@RequestMapping(ApiVersionPaths.ADMIN_V1 + "/audit-logs")
@Tag(name = "Admin Audit Logs", description = "Audit log query operations")
class AdminAuditController(
    private val auditService: AuditService,
) : AdminController {
    override val apiVersion: SupportedApiVersion = SupportedApiVersion.V1

    companion object {
        private const val MAX_LIMIT = 500
    }

    @GetMapping("/entity/{entityType}/{entityId}")
    @Operation(summary = "Get audit logs by entity")
    fun getByEntity(
        @Parameter(description = "Entity type (e.g., USER, ORDER)") @PathVariable entityType: String,
        @Parameter(description = "Entity ID") @PathVariable entityId: String,
    ): ResponseEntity<List<AuditLogResponse>> {
        val logs = auditService.findByEntity(entityType.uppercase(), entityId)
        return ResponseEntity.ok(logs.map { AuditLogResponse.from(it) })
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get audit logs for a specific user")
    fun getByUserId(
        @Parameter(description = "User ID") @PathVariable userId: Long,
    ): ResponseEntity<List<AuditLogResponse>> {
        val logs = auditService.findByEntity("USER", userId.toString())
        return ResponseEntity.ok(logs.map { AuditLogResponse.from(it) })
    }

    @GetMapping("/performer/{performerId}")
    @Operation(summary = "Get audit logs by performer (admin who performed actions)")
    fun getByPerformer(
        @Parameter(description = "Performer (admin) ID") @PathVariable performerId: Long,
        @Parameter(description = "Maximum number of logs to return") @RequestParam(defaultValue = "100") limit: Int,
    ): ResponseEntity<List<AuditLogResponse>> {
        val logs = auditService.findByPerformer(performerId, limit.coerceIn(1, MAX_LIMIT))
        return ResponseEntity.ok(logs.map { AuditLogResponse.from(it) })
    }
}

/**
 * 감사 로그 응답 DTO
 */
data class AuditLogResponse(
    val id: Long,
    val action: AuditAction,
    val entityType: String,
    val entityId: String,
    val performedBy: Long,
    val performedAt: Instant,
    val details: String?,
    val ipAddress: String?,
) {
    companion object {
        fun from(log: AuditLog): AuditLogResponse =
            AuditLogResponse(
                id = log.id,
                action = log.action,
                entityType = log.entityType,
                entityId = log.entityId,
                performedBy = log.performedBy,
                performedAt = log.performedAt,
                details = log.details,
                ipAddress = log.ipAddress,
            )
    }
}
