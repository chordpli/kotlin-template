package com.template.common.audit

/**
 * 감사 로그 액션 유형을 나타내는 열거형.
 *
 * 액션은 작업 유형별로 분류됩니다:
 * - CRUD 작업 (CREATE, READ, UPDATE, DELETE)
 * - 상태 변경 (ACTIVATE, DEACTIVATE, SUSPEND)
 * - 인증 (LOGIN, LOGOUT, LOGIN_FAILED)
 * - 관리 작업 (EXPORT, IMPORT, BULK_DELETE)
 */
enum class AuditAction {
    // CRUD 작업
    CREATE,
    READ,
    UPDATE,
    DELETE,

    // 상태 변경
    ACTIVATE,
    DEACTIVATE,
    SUSPEND,

    // 인증
    LOGIN,
    LOGOUT,
    LOGIN_FAILED,

    // 관리 작업
    EXPORT,
    IMPORT,
    BULK_DELETE,
    FORCE_UPDATE,
}
