package com.template.common.web.version

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseEntity

private val logger = KotlinLogging.logger {}

/**
 * 버전이 지정된 API 컨트롤러를 위한 마커 인터페이스.
 *
 * 이 인터페이스를 구현하는 컨트롤러는 애플리케이션의
 * API 버전 관리 규칙을 따른다는 것을 나타냅니다.
 *
 * 사용법:
 * ```kotlin
 * @RestController
 * @RequestMapping(ApiVersionPaths.V1 + "/users")
 * class UserController : VersionedController {
 *     override val apiVersion = SupportedApiVersion.V1
 * }
 * ```
 */
interface VersionedController {
    /**
     * 이 컨트롤러가 제공하는 API 버전.
     */
    val apiVersion: SupportedApiVersion
        get() = SupportedApiVersion.CURRENT
}

/**
 * 관리자 API 컨트롤러를 위한 마커 인터페이스.
 *
 * 관리자 컨트롤러는 높은 권한을 가지며 다른 기본 경로를 사용합니다
 * (/api/vX 대신 /admin/vX).
 */
interface AdminController : VersionedController

/**
 * 버전이 지정된 API 컨트롤러를 위한 추상 기본 클래스.
 *
 * 버전이 지정된 엔드포인트를 위한 공통 기능을 제공합니다:
 * - 버전 헤더 삽입
 * - 지원 중단 경고 헤더
 * - 응답 생성 유틸리티
 *
 * 사용법:
 * ```kotlin
 * @RestController
 * @RequestMapping(ApiVersionPaths.V1 + "/users")
 * class UserController : AbstractVersionedController(SupportedApiVersion.V1) {
 *     // 컨트롤러 메서드
 * }
 * ```
 *
 * @property apiVersion 이 컨트롤러가 제공하는 API 버전
 */
abstract class AbstractVersionedController(
    override val apiVersion: SupportedApiVersion,
) : VersionedController {
    /**
     * 버전 헤더가 포함된 ResponseEntity를 생성합니다.
     *
     * @param body 응답 본문
     * @return 버전 헤더가 추가된 ResponseEntity
     */
    protected fun <T> withVersionHeaders(body: T): ResponseEntity<T> =
        ResponseEntity
            .ok()
            .headers(buildVersionHeaders())
            .body(body)

    /**
     * 버전 헤더와 사용자 정의 상태 코드가 포함된 ResponseEntity를 생성합니다.
     *
     * @param status HTTP 상태 코드
     * @param body 응답 본문
     * @return 버전 헤더가 추가된 ResponseEntity
     */
    protected fun <T> withVersionHeaders(
        status: Int,
        body: T,
    ): ResponseEntity<T> =
        ResponseEntity
            .status(status)
            .headers(buildVersionHeaders())
            .body(body)

    /**
     * 버전 정보가 포함된 HTTP 헤더를 생성합니다.
     *
     * 포함 내용:
     * - X-API-Version: 현재 버전 번호
     * - Deprecation: (지원 중단된 경우) RFC 8594에 따른 지원 중단 알림
     * - Sunset: (지원 중단 날짜가 있는 경우) RFC 8594에 따른 서비스 종료 날짜
     *
     * @return 버전 정보가 포함된 HttpHeaders
     */
    protected fun buildVersionHeaders(): HttpHeaders =
        HttpHeaders().apply {
            set("X-API-Version", apiVersion.pathSegment)

            if (apiVersion.status == VersionStatus.DEPRECATED ||
                apiVersion.status == VersionStatus.SUNSET
            ) {
                // RFC 8594: Deprecation 헤더
                set("Deprecation", "true")
                logger.warn { "지원 중단된 API 버전에 대한 요청: ${apiVersion.pathSegment}" }
            }
        }

    /**
     * 이 컨트롤러에 대한 지원 중단 경고를 로깅합니다.
     * 지원 중단된 엔드포인트 메서드에서 이 메서드를 호출하세요.
     *
     * @param endpoint 호출된 엔드포인트 경로
     * @param alternative 대신 사용할 대체 엔드포인트 (선택사항)
     */
    protected fun logDeprecationWarning(
        endpoint: String,
        alternative: String? = null,
    ) {
        val message =
            buildString {
                append("지원 중단된 API 엔드포인트 호출됨: ${apiVersion.pathSegment}$endpoint")
                alternative?.let { append(" - 대신 $it 을(를) 사용하세요") }
            }
        logger.warn { message }
    }
}

/**
 * 관리자용 버전 컨트롤러를 위한 추상 기본 클래스.
 *
 * 관리자 전용 기능으로 [AbstractVersionedController]를 확장합니다.
 *
 * @property apiVersion 이 컨트롤러가 제공하는 API 버전
 */
abstract class AbstractAdminController(
    apiVersion: SupportedApiVersion,
) : AbstractVersionedController(apiVersion),
    AdminController

/**
 * 모든 ResponseEntity에 버전 헤더를 추가하는 확장 함수.
 *
 * @param version 헤더에 포함할 API 버전
 * @return 버전 헤더가 추가된 새로운 ResponseEntity
 */
fun <T> ResponseEntity<T>.withApiVersion(version: SupportedApiVersion): ResponseEntity<T> {
    val headers = HttpHeaders()
    headers.set("X-API-Version", version.pathSegment)

    if (version.status == VersionStatus.DEPRECATED || version.status == VersionStatus.SUNSET) {
        headers.set("Deprecation", "true")
    }

    return ResponseEntity
        .status(this.statusCode)
        .headers(headers)
        .headers(this.headers)
        .body(this.body)
}

/**
 * 버전 번호를 사용하여 버전 헤더를 추가하는 확장 함수.
 *
 * @param versionNumber API 버전 번호
 * @return 버전 헤더가 추가된 새로운 ResponseEntity
 */
fun <T> ResponseEntity<T>.withApiVersion(versionNumber: Int): ResponseEntity<T> {
    val version =
        SupportedApiVersion.fromNumber(versionNumber)
            ?: SupportedApiVersion.CURRENT
    return withApiVersion(version)
}
