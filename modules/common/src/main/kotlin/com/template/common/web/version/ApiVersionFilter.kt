package com.template.common.web.version

import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.web.filter.OncePerRequestFilter

private val logger = KotlinLogging.logger {}

/** API 버전 필터의 HIGHEST_PRECEDENCE 로부터의 필터 순서 오프셋. */
private const val FILTER_ORDER_OFFSET = 10

/**
 * 응답에 API 버전 헤더를 추가하는 서블릿 필터.
 *
 * 이 필터는:
 * - 요청 경로에서 API 버전을 추출합니다
 * - 모든 API 응답에 X-API-Version 헤더를 추가합니다
 * - 지원 중단된 버전에 대해 지원 중단 헤더를 추가합니다
 * - 버전이 지원 범위 내에 있는지 검증합니다
 *
 * 이 필터는 필터 체인의 초기에 실행되어 에러 응답에도
 * 버전 헤더가 포함되도록 보장합니다.
 *
 * 설정:
 * 애플리케이션 설정에서 빈으로 등록하여 활성화하세요:
 * ```kotlin
 * @Bean
 * fun apiVersionFilter(config: ApiVersionConfig) = ApiVersionFilter(config)
 * ```
 */
@Order(Ordered.HIGHEST_PRECEDENCE + FILTER_ORDER_OFFSET)
class ApiVersionFilter(
    private val config: ApiVersionConfig,
) : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val requestPath = request.requestURI

        // 버전이 지정된 API 엔드포인트인 경우 경로에서 버전 추출
        val version = extractVersionFromPath(requestPath)

        if (version != null) {
            // 버전 헤더 추가
            if (config.includeVersionHeader) {
                response.setHeader(config.versionHeaderName, "v$version")
            }

            // 버전이 지원 중단되었는지 확인하고 지원 중단 헤더 추가
            val supportedVersion = SupportedApiVersion.fromNumber(version)
            if (supportedVersion != null && config.deprecationWarningHeader) {
                addDeprecationHeaders(response, supportedVersion)
            }

            // 버전이 지원되는지 검증
            if (!config.isVersionSupported(version)) {
                logger.warn { "지원되지 않는 API 버전이 요청됨: v$version at $requestPath" }
            }
        }

        filterChain.doFilter(request, response)
    }

    /**
     * 요청 경로에서 API 버전 번호를 추출합니다.
     *
     * /api/vX 및 /admin/vX 패턴을 모두 지원합니다.
     *
     * @param path 요청 경로
     * @return 버전 번호 또는 찾지 못한 경우 null
     */
    private fun extractVersionFromPath(path: String): Int? {
        // 패턴: /(api|admin)/v(\d+)/...
        val versionPattern = Regex("^/(api|admin)/v(\\d+)/.*")
        val match = versionPattern.find(path) ?: return null
        return match.groupValues[2].toIntOrNull()
    }

    /**
     * 지원 중단된 API 버전에 대해 지원 중단 헤더를 추가합니다.
     *
     * RFC 8594 헤더를 구현합니다:
     * - Deprecation: true
     * - Sunset: ISO-8601 날짜 (사용 가능한 경우)
     * - Link: rel="deprecation" (문서 링크)
     *
     * @param response HTTP 응답
     * @param version API 버전
     */
    private fun addDeprecationHeaders(
        response: HttpServletResponse,
        version: SupportedApiVersion,
    ) {
        if (version.status == VersionStatus.DEPRECATED ||
            version.status == VersionStatus.SUNSET
        ) {
            response.setHeader("Deprecation", "true")
            response.setHeader(
                "Link",
                "</api-docs/versions>; rel=\"deprecation\"; type=\"text/html\"",
            )

            logger.debug { "API 버전에 대한 지원 중단 헤더 추가됨: ${version.pathSegment}" }
        }
    }

    /**
     * 요청 경로가 필터링되어야 하는지 결정합니다.
     *
     * 제외 대상:
     * - 헬스 체크 엔드포인트
     * - Actuator 엔드포인트
     * - 정적 리소스
     * - Swagger/OpenAPI 엔드포인트
     *
     * @param request HTTP 요청
     * @return 요청이 필터링되지 않아야 하면 true
     */
    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        val path = request.requestURI
        return path.startsWith("/health") ||
            path.startsWith("/actuator") ||
            path.startsWith("/swagger") ||
            path.startsWith("/v3/api-docs") ||
            path.startsWith("/webjars") ||
            path.endsWith(".css") ||
            path.endsWith(".js") ||
            path.endsWith(".ico")
    }
}

/**
 * API 버전 정보를 추출하고 보관하는 요청 래퍼.
 *
 * 컨트롤러에서 요청된 API 버전에 접근하는 데 사용할 수 있습니다:
 * ```kotlin
 * @GetMapping
 * fun list(request: HttpServletRequest): ResponseEntity<List<Item>> {
 *     val version = ApiVersionRequestContext.getVersion(request)
 *     // 버전별 로직
 * }
 * ```
 */
object ApiVersionRequestContext {
    private const val VERSION_ATTRIBUTE = "api.version"
    private const val VERSION_STATUS_ATTRIBUTE = "api.version.status"

    /**
     * 요청 속성에 API 버전을 저장합니다.
     *
     * @param request HTTP 요청
     * @param version API 버전
     */
    fun setVersion(
        request: HttpServletRequest,
        version: SupportedApiVersion,
    ) {
        request.setAttribute(VERSION_ATTRIBUTE, version.number)
        request.setAttribute(VERSION_STATUS_ATTRIBUTE, version.status)
    }

    /**
     * 요청 속성에서 API 버전을 가져옵니다.
     *
     * @param request HTTP 요청
     * @return API 버전 번호 또는 설정되지 않은 경우 null
     */
    fun getVersion(request: HttpServletRequest): Int? = request.getAttribute(VERSION_ATTRIBUTE) as? Int

    /**
     * 요청 속성에서 API 버전 상태를 가져옵니다.
     *
     * @param request HTTP 요청
     * @return 버전 상태 또는 설정되지 않은 경우 null
     */
    fun getVersionStatus(request: HttpServletRequest): VersionStatus? =
        request.getAttribute(VERSION_STATUS_ATTRIBUTE) as? VersionStatus

    /**
     * 요청에서 전체 SupportedApiVersion을 가져옵니다.
     *
     * @param request HTTP 요청
     * @return SupportedApiVersion 또는 설정되지 않은 경우 null
     */
    fun getSupportedVersion(request: HttpServletRequest): SupportedApiVersion? {
        val version = getVersion(request) ?: return null
        return SupportedApiVersion.fromNumber(version)
    }
}
