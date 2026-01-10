package com.template.common.web.version

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * API 버전 관리를 위한 설정 프로퍼티.
 *
 * 이 설정을 통해 기본 경로, 기본 버전, 지원 중단 처리 등
 * API 버전 동작을 커스터마이징할 수 있습니다.
 *
 * application.yml 설정 예시:
 * ```yaml
 * api:
 *   version:
 *     base-path: /api
 *     default-version: 1
 *     include-version-header: true
 *     deprecation-warning-header: true
 * ```
 *
 * @property basePath 공개 API의 기본 경로 접두사 (기본값: "/api")
 * @property adminBasePath 관리자 API의 기본 경로 접두사 (기본값: "/admin")
 * @property defaultVersion 버전이 지정되지 않았을 때의 기본 API 버전 (기본값: 1)
 * @property includeVersionHeader 응답에 X-API-Version 헤더를 추가할지 여부
 * @property versionHeaderName API 버전 헤더 이름 (기본값: "X-API-Version")
 * @property deprecationWarningHeader RFC 8594에 따라 지원 중단 헤더를 추가할지 여부
 * @property allowDeprecatedVersions 지원 중단된 버전에 대한 요청을 허용할지 여부
 * @property minimumVersion 최소 지원 API 버전 (기본값: 1)
 * @property maximumVersion 최대 지원 API 버전
 */
@ConfigurationProperties(prefix = "api.version")
data class ApiVersionConfig(
    val basePath: String = "/api",
    val adminBasePath: String = "/admin",
    val defaultVersion: Int = 1,
    val includeVersionHeader: Boolean = true,
    val versionHeaderName: String = "X-API-Version",
    val deprecationWarningHeader: Boolean = true,
    val allowDeprecatedVersions: Boolean = true,
    val minimumVersion: Int = 1,
    val maximumVersion: Int = SupportedApiVersion.entries.maxOf { it.number },
) {
    /**
     * 버전 번호가 지원되는지 검증합니다.
     *
     * @param version 검증할 버전 번호
     * @return 버전이 지원 범위 내에 있으면 true
     */
    fun isVersionSupported(version: Int): Boolean = version in minimumVersion..maximumVersion

    /**
     * 주어진 버전과 리소스 경로에 대한 전체 API 경로를 생성합니다.
     *
     * @param version API 버전 번호
     * @param resourcePath 리소스 경로 (예: "/users")
     * @param isAdmin 관리자 API인지 여부
     * @return 전체 경로 (예: "/api/v1/users")
     */
    fun buildPath(
        version: Int,
        resourcePath: String,
        isAdmin: Boolean = false,
    ): String {
        val prefix = if (isAdmin) adminBasePath else basePath
        val versionSegment = "v$version"
        val normalizedResource = resourcePath.removePrefix("/")
        return "$prefix/$versionSegment/$normalizedResource"
    }

    /**
     * 기본 버전에 대한 전체 API 경로를 생성합니다.
     *
     * @param resourcePath 리소스 경로 (예: "/users")
     * @param isAdmin 관리자 API인지 여부
     * @return 전체 경로 (예: "/api/v1/users")
     */
    fun buildDefaultPath(
        resourcePath: String,
        isAdmin: Boolean = false,
    ): String = buildPath(defaultVersion, resourcePath, isAdmin)
}

/**
 * RequestMapping 어노테이션에서 사용할 API 버전 상수.
 *
 * 이 상수들은 컴파일 타임에 안전한 버전 접두사를 제공합니다.
 *
 * 사용법:
 * ```kotlin
 * @RequestMapping(ApiVersionPaths.V1 + "/users")
 * class UserController
 * ```
 */
object ApiVersionPaths {
    /** 버전 1 공개 API 접두사: "/api/v1" */
    const val V1 = "/api/v1"

    /** 버전 2 공개 API 접두사: "/api/v2" */
    const val V2 = "/api/v2"

    /** 버전 1 관리자 API 접두사: "/admin/v1" */
    const val ADMIN_V1 = "/admin/v1"

    /** 버전 2 관리자 API 접두사: "/admin/v2" */
    const val ADMIN_V2 = "/admin/v2"

    /** 헬스 체크 엔드포인트 (버전 관리 없음) */
    const val HEALTH = "/health"

    /** Actuator 엔드포인트 (버전 관리 없음) */
    const val ACTUATOR = "/actuator"
}
