package com.template.core.domain.model

/**
 * 도메인 엔티티를 위한 마커 인터페이스.
 *
 * 엔티티는 시간이 지나고 표현이 달라져도 지속되는
 * 고유한 정체성을 가진 객체입니다.
 *
 * 엔티티:
 * - 고유한 식별자를 가짐
 * - 가변적임 (상태가 시간에 따라 변경될 수 있음)
 * - 동등성은 속성이 아닌 식별자를 기반으로 판단
 */
interface Entity<ID> {
    val id: ID
}
