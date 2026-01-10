package com.template.user.domain.event

import com.template.core.domain.event.UpcasterChain

/**
 * User 이벤트 업캐스터 체인을 생성하는 팩토리.
 *
 * User 도메인의 업캐스터 구성을 중앙 집중화합니다.
 * 이벤트 스키마가 진화할 때 여기에 업캐스터를 추가하세요.
 *
 * ## 업캐스터 추가 시기
 *
 * 다음이 필요할 때 업캐스터를 추가합니다:
 * - 기존 이벤트에 새로운 필수 필드 추가
 * - 이벤트 페이로드의 필드 이름 변경
 * - 필드 타입이나 구조 변경
 * - 필드 분할 또는 병합
 *
 * ## 예시: V1 -> V2 업캐스터 추가
 *
 * UserCreatedEvent 스키마가 변경될 때 (예: `locale` 필드 추가):
 *
 * ```kotlin
 * class UserCreatedV1toV2Upcaster : EventUpcaster<UserCreatedEvent> {
 *     override val eventType = "com.template.user.user-created"
 *     override val fromVersion = 1
 *     override val toVersion = 2
 *
 *     override fun upcast(payload: ObjectNode): ObjectNode =
 *         payload.apply {
 *             if (!has("locale")) {
 *                 put("locale", "en")
 *             }
 *         }
 * }
 * ```
 *
 * 그런 다음 [createChain]에 등록합니다:
 * ```kotlin
 * fun createChain() = UpcasterChain(listOf(
 *     UserCreatedV1toV2Upcaster(),
 * ))
 * ```
 *
 * ## 이벤트 컨슈머에서의 사용
 *
 * ```kotlin
 * val chain = UserEventUpcasters.createChain()
 * val (version, payload) = chain.upcast(eventType, eventVersion, jsonPayload)
 * val event = objectMapper.readValue(payload, UserCreatedEvent::class.java)
 * ```
 */
object UserEventUpcasters {
    /**
     * 등록된 모든 User 이벤트 업캐스터로 업캐스터 체인을 생성합니다.
     *
     * 체인이 자동으로 다중 버전 업그레이드를 처리합니다:
     * V1 -> V2 -> V3 -> ... -> 최신
     *
     * @return 초기 설정을 위한 빈 체인 (아직 스키마 마이그레이션 없음)
     */
    fun createChain(): UpcasterChain =
        UpcasterChain(
            emptyList(),
            // 스키마가 진화하면 업캐스터 추가:
            // listOf(
            //     UserCreatedV1toV2Upcaster(),
            //     UserCreatedV2toV3Upcaster(),
            // ),
        )

    /**
     * 주어진 User 이벤트 타입의 현재(최신) 버전을 반환합니다.
     *
     * 이벤트 버전을 증가시킬 때 이것을 업데이트하세요.
     */
    fun getCurrentVersion(eventType: String): Int =
        when (eventType) {
            "com.template.user.user-created" -> 1
            "com.template.user.user-updated" -> 1
            "com.template.user.user-email-changed" -> 1
            "com.template.user.user-status-changed" -> 1
            "com.template.user.user-deleted" -> 1
            else -> 1
        }
}
