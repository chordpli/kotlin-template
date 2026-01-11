package com.template.core.application.service

import com.template.core.application.port.output.EventPublisher
import com.template.core.application.port.output.Repository
import com.template.core.domain.model.AggregateRoot

/**
 * 애그리거트를 수정하는 커맨드 서비스의 추상 기본 클래스.
 *
 * 다음을 위한 공통 기능을 제공합니다:
 * - 애그리거트 저장
 * - 도메인 이벤트 발행
 * - 발행 후 이벤트 클리어
 *
 * 저장-이벤트발행 패턴을 중앙화하여 커맨드 서비스의 보일러플레이트를 줄입니다.
 *
 * 사용법:
 * ```kotlin
 * @Service
 * class CreateUserService(
 *     override val repository: UserRepositoryPort,
 *     override val eventPublisher: EventPublisher,
 * ) : AbstractCommandService<User, UserId>(), CreateUserUseCase {
 *
 *     override fun execute(command: CreateUserCommand): User {
 *         val user = User.create(...)
 *         return saveAndPublishEvents(user)
 *     }
 * }
 * ```
 *
 * @param T 애그리거트 루트 타입
 * @param ID 애그리거트 ID 타입
 */
abstract class AbstractCommandService<T : AggregateRoot<ID>, ID> {
    /**
     * 애그리거트를 영속화하기 위한 리포지토리.
     * 구체 구현체에서 제공해야 합니다.
     */
    protected abstract val repository: Repository<T, ID>

    /**
     * 도메인 이벤트를 발행하기 위한 이벤트 퍼블리셔.
     * 구체 구현체에서 제공해야 합니다.
     */
    protected abstract val eventPublisher: EventPublisher

    /**
     * 애그리거트를 저장하고 기록된 모든 도메인 이벤트를 발행합니다.
     *
     * 이 메서드는:
     * 1. 리포지토리를 통해 애그리거트를 영속화합니다
     * 2. 저장된 애그리거트의 모든 도메인 이벤트를 발행합니다
     * 3. 애그리거트에서 도메인 이벤트를 클리어합니다
     *
     * @param aggregate 저장할 애그리거트
     * @return 저장된 애그리거트
     */
    protected fun saveAndPublishEvents(aggregate: T): T {
        val saved = repository.save(aggregate)
        publishAndClearEvents(saved)
        return saved
    }

    /**
     * 모든 애그리거트를 저장하고 도메인 이벤트를 발행합니다.
     *
     * @param aggregates 저장할 애그리거트들
     * @return 저장된 애그리거트들
     */
    protected fun saveAllAndPublishEvents(aggregates: List<T>): List<T> = aggregates.map { saveAndPublishEvents(it) }

    /**
     * 애그리거트의 이벤트를 발행하고 클리어합니다.
     *
     * 저장 없이 이벤트를 발행해야 하거나,
     * 다른 저장 메커니즘을 사용할 때 유용합니다.
     *
     * @param aggregate 이벤트를 발행할 애그리거트
     */
    protected fun publishAndClearEvents(aggregate: T) {
        val events = aggregate.domainEvents()
        if (events.isNotEmpty()) {
            eventPublisher.publishAll(events)
            aggregate.clearDomainEvents()
        }
    }
}

/**
 * 리포지토리 접근이 필요 없는 서비스를 위한 경량 버전.
 *
 * 서비스가 이벤트 발행만 필요하고 애그리거트를 직접 저장하지 않을 때 사용합니다
 * (예: 오케스트레이션 서비스).
 *
 * 사용법:
 * ```kotlin
 * @Service
 * class NotificationService(
 *     override val eventPublisher: EventPublisher,
 * ) : EventPublishingService() {
 *
 *     fun notifyUserCreated(user: User) {
 *         publishAndClearEvents(user)
 *     }
 * }
 * ```
 */
abstract class EventPublishingService {
    protected abstract val eventPublisher: EventPublisher

    /**
     * 애그리거트의 이벤트를 발행하고 클리어합니다.
     */
    protected fun <T : AggregateRoot<*>> publishAndClearEvents(aggregate: T) {
        val events = aggregate.domainEvents()
        if (events.isNotEmpty()) {
            eventPublisher.publishAll(events)
            aggregate.clearDomainEvents()
        }
    }

    /**
     * 다수의 애그리거트의 이벤트를 발행하고 클리어합니다.
     */
    protected fun <T : AggregateRoot<*>> publishAndClearEvents(aggregates: List<T>) {
        aggregates.forEach { publishAndClearEvents(it) }
    }
}
