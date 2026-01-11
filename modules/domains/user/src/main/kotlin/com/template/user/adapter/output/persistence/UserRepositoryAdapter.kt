package com.template.user.adapter.output.persistence

import com.template.common.pagination.CursorPage
import com.template.common.pagination.CursorRequest
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.domain.PageRequest
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Repository

private val logger = KotlinLogging.logger {}

/**
 * JPA를 사용하여 UserRepositoryPort를 구현하는 어댑터.
 *
 * 이 어댑터는 도메인 모델과 JPA 엔티티 간의 변환을 처리하여
 * 도메인 계층을 영속성 관심사로부터 깨끗하게 유지합니다.
 *
 * 확장 가능한 데이터 접근을 위해 커서 기반 페이지네이션을 지원합니다.
 */
@Repository
class UserRepositoryAdapter(
    private val jpaRepository: UserJpaRepository,
    private val mapper: UserMapper,
) : UserRepositoryPort {
    override fun save(aggregate: User): User {
        logger.debug { "사용자 저장 중: ${aggregate.id}" }

        // 새 사용자인지 업데이트인지 확인
        val existingEntity = jpaRepository.findByIdOrNull(aggregate.id.value)

        val entity =
            if (existingEntity != null) {
                mapper.updateEntity(existingEntity, aggregate)
            } else {
                mapper.toEntity(aggregate)
            }

        val savedEntity = jpaRepository.save(entity)
        return mapper.toDomain(savedEntity)
    }

    override fun findById(id: UserId): User? = jpaRepository.findByIdOrNull(id.value)?.let { mapper.toDomain(it) }

    override fun existsById(id: UserId): Boolean = jpaRepository.existsById(id.value)

    override fun deleteById(id: UserId) {
        jpaRepository.deleteById(id.value)
    }

    override fun findAll(): List<User> = mapper.toDomainList(jpaRepository.findAll())

    override fun findByEmail(email: Email): User? = jpaRepository.findByEmail(email.value)?.let { mapper.toDomain(it) }

    override fun existsByEmail(email: Email): Boolean = jpaRepository.existsByEmail(email.value)

    override fun findAllWithCursor(request: CursorRequest): CursorPage<User> {
        logger.debug { "커서로 사용자 조회 중: ${request.cursor}, limit: ${request.limit}" }

        // 다음 페이지가 있는지 확인하기 위해 limit보다 하나 더 조회
        val pageable = PageRequest.of(0, request.limit + 1)

        val cursor = request.cursor
        val entities =
            when {
                cursor == null -> {
                    // 첫 페이지 - 커서 없음
                    jpaRepository.findFromStart(pageable)
                }
                request.direction == CursorRequest.Direction.FORWARD -> {
                    jpaRepository.findByCursorForward(cursor, pageable)
                }
                else -> {
                    // 역방향 - 일관된 순서를 유지하기 위해 결과를 뒤집음
                    jpaRepository.findByCursorBackward(cursor, pageable).reversed()
                }
            }

        val users = mapper.toDomainList(entities)

        return CursorPage.of(
            items = users,
            request = request,
            idExtractor = { it.id.value },
            totalCount = null, // 성능을 위해 생략; 필요시 별도로 조회 가능
        )
    }

    override fun count(): Long = jpaRepository.count()
}
