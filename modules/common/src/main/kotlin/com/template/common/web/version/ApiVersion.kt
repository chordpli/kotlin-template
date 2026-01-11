package com.template.common.web.version

/**
 * 컨트롤러에 API 버전을 지정하기 위한 어노테이션.
 *
 * 이 어노테이션은 [VersionedController]와 함께 동작하여
 * 애플리케이션 전반에 걸쳐 일관된 API 버전 관리를 제공합니다.
 *
 * 사용법:
 * ```kotlin
 * @RestController
 * @ApiVersion(1)
 * @RequestMapping("/users")
 * class UserController : VersionedController
 * ```
 *
 * 전체 경로는 다음과 같이 해석됩니다: `/api/v1/users`
 *
 * @property value API 버전 번호 (예: 1, 2)
 * @property deprecated 이 API 버전이 더 이상 사용되지 않는지 여부
 * @property sunset ISO-8601 형식의 서비스 종료 예정일 (선택사항, 예: "2025-12-31")
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
annotation class ApiVersion(
    val value: Int,
    val deprecated: Boolean = false,
    val sunset: String = "",
)

/**
 * 지원되는 API 버전 열거형.
 *
 * 모든 API 버전의 특성과 생명주기 상태를
 * 중앙에서 관리하는 레지스트리를 제공합니다.
 */
enum class SupportedApiVersion(
    val number: Int,
    val status: VersionStatus,
    val description: String,
) {
    V1(1, VersionStatus.CURRENT, "Initial stable API version"),
    V2(2, VersionStatus.PREVIEW, "Next generation API with breaking changes"),
    ;

    /**
     * 이 버전의 URL 경로 세그먼트를 반환합니다.
     */
    val pathSegment: String
        get() = "v$number"

    companion object {
        /**
         * 현재 권장되는 API 버전.
         */
        val CURRENT: SupportedApiVersion = V1

        /**
         * 버전 번호로 버전을 찾습니다.
         *
         * @param number 찾을 버전 번호
         * @return 해당하는 SupportedApiVersion 또는 찾지 못한 경우 null
         */
        fun fromNumber(number: Int): SupportedApiVersion? = entries.find { it.number == number }

        /**
         * 경로 세그먼트로 버전을 찾습니다 (예: "v1", "v2").
         *
         * @param segment 찾을 경로 세그먼트
         * @return 해당하는 SupportedApiVersion 또는 찾지 못한 경우 null
         */
        fun fromPathSegment(segment: String): SupportedApiVersion? {
            val number = segment.removePrefix("v").toIntOrNull() ?: return null
            return fromNumber(number)
        }
    }
}

/**
 * API 버전 생명주기 상태.
 */
enum class VersionStatus {
    /**
     * 프로덕션 사용을 위한 현재 권장 버전.
     */
    CURRENT,

    /**
     * 지원 중단된 버전 - 여전히 동작하지만 제거 예정.
     * 클라이언트는 새로운 버전으로 마이그레이션해야 합니다.
     */
    DEPRECATED,

    /**
     * 미리보기 버전 - 테스트용으로 사용 가능하지만 프로덕션에는 적합하지 않음.
     * 사전 통보 없이 변경될 수 있습니다.
     */
    PREVIEW,

    /**
     * 서비스 종료 버전 - 읽기 전용 또는 제한된 기능만 제공.
     * 곧 제거될 예정입니다.
     */
    SUNSET,
}
