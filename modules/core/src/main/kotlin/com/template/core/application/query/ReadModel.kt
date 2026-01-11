package com.template.core.application.query

/**
 * CQRS의 읽기 모델(Projection)을 위한 마커 인터페이스.
 *
 * 읽기 모델은 조회 작업에 최적화된 비정규화된 뷰입니다.
 * 도메인 Aggregate와는 다음과 같은 점에서 다릅니다:
 * - 비즈니스 로직이나 불변식이 없음
 * - 불변 데이터 구조
 * - 특정 조회 요구사항에 최적화됨
 * - 미리 계산되거나 비정규화된 데이터를 포함할 수 있음
 *
 * 사용 예:
 * ```kotlin
 * data class UserReadModel(
 *     val id: Long,
 *     val email: String,
 *     val fullName: String,  // 미리 계산된 필드
 *     val status: String,
 *     val createdAt: Instant,
 * ) : ReadModel
 * ```
 */
interface ReadModel

/**
 * 타입화된 식별자를 가진 읽기 모델.
 *
 * 제네릭 작업에서 ID 타입을 참조해야 할 때 사용합니다.
 *
 * @param ID 식별자 타입
 */
interface IdentifiableReadModel<ID> : ReadModel {
    /**
     * 이 읽기 모델의 고유 식별자.
     */
    val id: ID
}

/**
 * 감사(Audit) 정보를 가진 읽기 모델.
 *
 * 생성/수정 타임스탬프를 노출해야 하는 읽기 모델에 유용합니다.
 */
interface AuditableReadModel : ReadModel {
    /**
     * 레코드 생성 시각.
     */
    val createdAt: java.time.Instant

    /**
     * 레코드 마지막 수정 시각.
     */
    val updatedAt: java.time.Instant?
}

/**
 * 식별 가능하고 감사 가능한 읽기 모델의 특성을 결합한 인터페이스.
 *
 * @param ID 식별자 타입
 */
interface FullReadModel<ID> :
    IdentifiableReadModel<ID>,
    AuditableReadModel
