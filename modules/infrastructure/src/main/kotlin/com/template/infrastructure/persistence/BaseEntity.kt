@file:Suppress("unused")

package com.template.infrastructure.persistence

/**
 * 하위 호환성을 위한 infrastructure-jpa 모듈 재내보내기(re-export).
 *
 * 새 코드는 com.template.jpa.entity 패키지에서 직접 import해야 합니다.
 *
 * @deprecated com.template.jpa.entity.BaseEntity를 대신 사용하세요
 */
typealias BaseEntity = com.template.jpa.entity.BaseEntity

/**
 * @deprecated com.template.jpa.entity.BaseEntityWithoutSoftDelete를 대신 사용하세요
 */
typealias BaseEntityWithoutSoftDelete = com.template.jpa.entity.BaseEntityWithoutSoftDelete

/**
 * @deprecated com.template.jpa.entity.MinimalBaseEntity를 대신 사용하세요
 */
typealias MinimalBaseEntity = com.template.jpa.entity.MinimalBaseEntity
