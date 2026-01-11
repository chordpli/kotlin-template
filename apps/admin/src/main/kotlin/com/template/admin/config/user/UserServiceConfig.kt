package com.template.admin.config.user

import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.input.ActivateUserUseCase
import com.template.user.application.port.input.DeactivateUserUseCase
import com.template.user.application.port.input.DeleteUserUseCase
import com.template.user.application.port.input.GetUserByIdUseCase
import com.template.user.application.port.input.GetUsersUseCase
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.application.service.ActivateUserService
import com.template.user.application.service.DeactivateUserService
import com.template.user.application.service.DeleteUserService
import com.template.user.application.service.GetUserByIdService
import com.template.user.application.service.GetUsersService
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * Admin용 User 유스케이스 Spring 설정.
 *
 * Admin에서 필요한 유스케이스만 등록합니다:
 * - 조회: GetUserByIdUseCase, GetUsersUseCase
 * - 상태 변경: ActivateUserUseCase, DeactivateUserUseCase
 * - 삭제: DeleteUserUseCase
 *
 * 참고: CreateUserUseCase, UpdateUserUseCase 등은 Service API에서만 제공합니다.
 *
 * @see com.template.admin.config.TransactionConfig
 */
@Configuration
class UserServiceConfig {
    // ===========================================
    // 커맨드 유스케이스 (쓰기 작업)
    // ===========================================

    @Bean
    fun activateUserUseCase(
        userRepository: UserRepositoryPort,
        eventPublisher: EventPublisher,
    ): ActivateUserUseCase = ActivateUserService(userRepository, eventPublisher)

    @Bean
    fun deactivateUserUseCase(
        userRepository: UserRepositoryPort,
        eventPublisher: EventPublisher,
    ): DeactivateUserUseCase = DeactivateUserService(userRepository, eventPublisher)

    @Bean
    fun deleteUserUseCase(
        userRepository: UserRepositoryPort,
        eventPublisher: EventPublisher,
    ): DeleteUserUseCase = DeleteUserService(userRepository, eventPublisher)

    // ===========================================
    // 쿼리 유스케이스 (읽기 작업)
    // ===========================================

    @Bean
    fun getUserByIdUseCase(userRepository: UserRepositoryPort): GetUserByIdUseCase =
        GetUserByIdService(userRepository)

    @Bean
    fun getUsersUseCase(userRepository: UserRepositoryPort): GetUsersUseCase =
        GetUsersService(userRepository)
}
