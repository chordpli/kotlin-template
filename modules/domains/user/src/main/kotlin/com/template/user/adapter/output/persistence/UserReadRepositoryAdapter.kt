package com.template.user.adapter.output.persistence

import com.template.common.pagination.CursorPage
import com.template.common.pagination.CursorRequest
import com.template.user.application.port.output.UserReadRepositoryPort
import com.template.user.application.query.UserReadModel
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.domain.PageRequest
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Repository

private val logger = KotlinLogging.logger {}

/**
 * JPA 프로젝션을 사용하여 UserReadRepositoryPort를 구현하는 어댑터.
 *
 * 이 어댑터는 UserReadModel을 사용하여 사용자 데이터에 대한 읽기 전용 접근을 제공합니다.
 * JPA를 사용하지만 전체 애그리거트를 로드하지 않고 읽기 모델로 직접 프로젝션합니다.
 *
 * 장점:
 * - 더 가벼운 메모리 사용량 (도메인 객체 생성 없음)
 * - 데이터베이스 수준의 프로젝션으로 최적화 가능
 * - 읽기와 쓰기 관심사의 명확한 분리
 */
@Repository
class UserReadRepositoryAdapter(
    private val jpaRepository: UserJpaRepository,
) : UserReadRepositoryPort {
    override fun findById(id: Long): UserReadModel? {
        logger.debug { "ID로 사용자 읽기 모델 조회 중: $id" }
        return jpaRepository.findByIdOrNull(id)?.toReadModel()
    }

    override fun findByEmail(email: String): UserReadModel? {
        logger.debug { "이메일로 사용자 읽기 모델 조회 중: $email" }
        return jpaRepository.findByEmail(email)?.toReadModel()
    }

    override fun findAllWithCursor(request: CursorRequest): CursorPage<UserReadModel> {
        logger.debug { "커서로 사용자 읽기 모델 조회 중: ${request.cursor}, limit: ${request.limit}" }

        val pageable = PageRequest.of(0, request.limit + 1)
        val cursor = request.cursor

        val entities =
            when {
                cursor == null -> jpaRepository.findFromStart(pageable)
                request.direction == CursorRequest.Direction.FORWARD -> {
                    jpaRepository.findByCursorForward(cursor, pageable)
                }
                else -> jpaRepository.findByCursorBackward(cursor, pageable).reversed()
            }

        val readModels = entities.map { it.toReadModel() }

        return CursorPage.of(
            items = readModels,
            request = request,
            idExtractor = { it.id },
            totalCount = null,
        )
    }

    override fun count(): Long = jpaRepository.count()

    private fun UserJpaEntity.toReadModel(): UserReadModel =
        UserReadModel.of(
            id = id,
            email = email,
            firstName = firstName,
            lastName = lastName,
            status = status.name,
            lastLoginAt = lastLoginAt,
            createdAt = createdAt,
        )
}
