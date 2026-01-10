package com.template.core.domain.event

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode

/**
 * 스키마 진화를 처리하기 위한 이벤트 업캐스터.
 *
 * 이벤트 스키마가 시간이 지남에 따라 변경될 때, 업캐스터는 역직렬화 전에
 * 이전 버전의 이벤트를 최신 버전으로 변환합니다.
 *
 * 이 패턴의 장점:
 * - 오래된 스키마를 가진 과거 이벤트를 읽을 수 있음
 * - 데이터 손실 없이 점진적인 스키마 마이그레이션 가능
 * - 기존 이벤트 저장소와의 하위 호환성 유지
 *
 * 사용 예:
 * ```kotlin
 * class UserCreatedEventUpcaster : EventUpcaster<UserCreatedEvent> {
 *     override val eventType = "com.template.user.user-created"
 *     override val fromVersion = 1
 *     override val toVersion = 2
 *
 *     override fun upcast(payload: ObjectNode): ObjectNode {
 *         // V1은 "name"을 가졌고, V2는 "firstName"과 "lastName"으로 분리됨
 *         val name = payload.get("name")?.asText() ?: ""
 *         val parts = name.split(" ", limit = 2)
 *         payload.put("firstName", parts.getOrElse(0) { "" })
 *         payload.put("lastName", parts.getOrElse(1) { "" })
 *         payload.remove("name")
 *         return payload
 *     }
 * }
 * ```
 *
 * @param T 업캐스팅 후의 대상 이벤트 타입
 */
interface EventUpcaster<T : DomainEvent> {
    /**
     * 이 업캐스터가 처리하는 CloudEvents 타입.
     * 예: "com.template.user.user-created"
     */
    val eventType: String

    /**
     * 변환 전의 소스 버전.
     */
    val fromVersion: Int

    /**
     * 변환 후의 타겟 버전.
     */
    val toVersion: Int

    /**
     * 이벤트 페이로드를 [fromVersion]에서 [toVersion]으로 변환합니다.
     *
     * @param payload 이전 이벤트 버전의 JSON 페이로드
     * @return [toVersion]과 호환되는 변환된 페이로드
     */
    fun upcast(payload: ObjectNode): ObjectNode

    /**
     * 이 업캐스터가 주어진 이벤트 타입과 버전을 처리할 수 있는지 확인합니다.
     */
    fun canUpcast(
        type: String,
        version: Int,
    ): Boolean = type == eventType && version == fromVersion
}

/**
 * 다중 버전 업그레이드를 위한 업캐스터 체인.
 *
 * 여러 버전을 거쳐 이벤트를 변환하기 위해 업캐스터들을 자동으로 연결합니다:
 * V1 -> V2 -> V3 -> ... -> 최신
 *
 * 예:
 * ```kotlin
 * val chain = UpcasterChain(
 *     listOf(
 *         UserCreatedV1toV2Upcaster(),  // V1 -> V2
 *         UserCreatedV2toV3Upcaster(),  // V2 -> V3
 *     )
 * )
 *
 * // 자동 체이닝: V1 -> V2 -> V3
 * val latestPayload = chain.upcast("com.template.user.user-created", 1, oldPayload)
 * ```
 */
class UpcasterChain(
    private val upcasters: List<EventUpcaster<*>>,
    private val objectMapper: ObjectMapper = ObjectMapper(),
) {
    private val upcasterMap: Map<Pair<String, Int>, EventUpcaster<*>> =
        upcasters.associateBy { it.eventType to it.fromVersion }

    /**
     * 이벤트 페이로드를 최신 버전으로 업캐스팅합니다.
     *
     * @param eventType CloudEvents 타입
     * @param currentVersion 페이로드의 현재 버전
     * @param payload JSON 페이로드 문자열
     * @return (최종 버전, 업캐스팅된 페이로드) 쌍
     */
    fun upcast(
        eventType: String,
        currentVersion: Int,
        payload: String,
    ): Pair<Int, String> {
        var version = currentVersion
        var node = objectMapper.readTree(payload) as ObjectNode

        while (true) {
            val upcaster = upcasterMap[eventType to version] ?: break
            node = upcaster.upcast(node)
            version = upcaster.toVersion
        }

        return version to objectMapper.writeValueAsString(node)
    }

    /**
     * JsonNode 페이로드를 최신 버전으로 업캐스팅합니다.
     *
     * @param eventType CloudEvents 타입
     * @param currentVersion 페이로드의 현재 버전
     * @param payload JSON 노드
     * @return (최종 버전, 업캐스팅된 페이로드 노드) 쌍
     */
    fun upcast(
        eventType: String,
        currentVersion: Int,
        payload: ObjectNode,
    ): Pair<Int, ObjectNode> {
        var version = currentVersion
        var node = payload

        while (true) {
            val upcaster = upcasterMap[eventType to version] ?: break
            node = upcaster.upcast(node)
            version = upcaster.toVersion
        }

        return version to node
    }

    /**
     * 주어진 이벤트 타입의 최신 버전을 반환합니다.
     */
    fun getLatestVersion(eventType: String): Int =
        upcasters
            .filter { it.eventType == eventType }
            .maxOfOrNull { it.toVersion }
            ?: 1

    /**
     * 주어진 이벤트 타입과 버전에 대해 업캐스팅이 필요한지 확인합니다.
     */
    fun needsUpcasting(
        eventType: String,
        version: Int,
    ): Boolean = upcasterMap.containsKey(eventType to version)
}

/**
 * 이벤트 업캐스터 레지스트리.
 *
 * 업캐스터를 등록하고 조회하기 위한 중앙 집중식 저장소를 제공합니다.
 * 의존성 주입 프레임워크와 함께 사용할 수 있습니다.
 */
class EventUpcasterRegistry {
    private val chains = mutableMapOf<String, UpcasterChain>()

    /**
     * 이벤트 타입에 대한 업캐스터 목록을 등록합니다.
     */
    fun register(
        eventType: String,
        upcasters: List<EventUpcaster<*>>,
        objectMapper: ObjectMapper = ObjectMapper(),
    ) {
        chains[eventType] = UpcasterChain(upcasters, objectMapper)
    }

    /**
     * 이벤트 타입에 대한 업캐스터 체인을 가져옵니다.
     */
    fun getChain(eventType: String): UpcasterChain? = chains[eventType]

    /**
     * 필요한 경우 이벤트 페이로드를 업캐스팅합니다.
     *
     * @return 업캐스팅된 페이로드, 또는 업캐스팅이 필요 없는 경우 원본
     */
    fun upcastIfNeeded(
        eventType: String,
        version: Int,
        payload: String,
    ): Pair<Int, String> = chains[eventType]?.upcast(eventType, version, payload) ?: (version to payload)
}
