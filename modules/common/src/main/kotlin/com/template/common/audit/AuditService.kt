package com.template.common.audit

/**
 * 감사 로깅 작업을 위한 서비스 인터페이스.
 *
 * 감사 로그를 기록하고 조회하는 메서드를 제공합니다.
 * 구현체는 인프라스트럭처 레이어에서 제공되어야 합니다.
 */
interface AuditService {
    /**
     * 감사 로그 항목을 기록합니다.
     *
     * @param request 액션 세부 정보가 포함된 감사 로그 요청
     * @return 생성된 감사 로그 항목
     */
    fun log(request: AuditLogRequest): AuditLog

    /**
     * 감사 로그 항목을 비동기로 기록합니다.
     *
     * 즉시 영속화가 필요하지 않은 중요도가 낮은
     * 감사 로깅에 사용합니다.
     *
     * @param request 액션 세부 정보가 포함된 감사 로그 요청
     */
    fun logAsync(request: AuditLogRequest)

    /**
     * 엔티티별 감사 로그를 조회합니다.
     *
     * @param entityType 엔티티 유형
     * @param entityId 엔티티 ID
     * @return 해당 엔티티의 감사 로그 목록
     */
    fun findByEntity(
        entityType: String,
        entityId: String,
    ): List<AuditLog>

    /**
     * 수행자별 감사 로그를 조회합니다.
     *
     * @param performedBy 액션을 수행한 사용자 ID
     * @param limit 반환할 최대 로그 수
     * @return 해당 수행자의 감사 로그 목록
     */
    fun findByPerformer(
        performedBy: Long,
        limit: Int = 100,
    ): List<AuditLog>
}

/**
 * 사용자 엔티티에 대한 감사 로그 요청을 생성하는 확장 함수.
 */
fun AuditService.logUserAction(
    action: AuditAction,
    userId: Long,
    performedBy: Long,
    details: String? = null,
    ipAddress: String? = null,
): AuditLog =
    log(
        AuditLogRequest(
            action = action,
            entityType = "USER",
            entityId = userId.toString(),
            performedBy = performedBy,
            details = details,
            ipAddress = ipAddress,
        ),
    )
