package com.template.service.config.user

import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.input.ActivateUserUseCase
import com.template.user.application.port.input.AuthenticateUseCase
import com.template.user.application.port.input.ChangeUserEmailUseCase
import com.template.user.application.port.input.CreateUserUseCase
import com.template.user.application.port.input.DeactivateUserUseCase
import com.template.user.application.port.input.DeleteUserUseCase
import com.template.user.application.port.input.GetUserByEmailUseCase
import com.template.user.application.port.input.GetUserByIdUseCase
import com.template.user.application.port.input.GetUsersUseCase
import com.template.user.application.port.input.LogoutUseCase
import com.template.user.application.port.input.RefreshTokenUseCase
import com.template.user.application.port.input.UpdateUserUseCase
import com.template.user.application.port.output.PasswordEncoderPort
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.application.port.output.TokenProviderPort
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.application.service.ActivateUserService
import com.template.user.application.service.AuthenticateService
import com.template.user.application.service.ChangeUserEmailService
import com.template.user.application.service.CreateUserService
import com.template.user.application.service.DeactivateUserService
import com.template.user.application.service.DeleteUserService
import com.template.user.application.service.GetUserByEmailService
import com.template.user.application.service.GetUserByIdService
import com.template.user.application.service.GetUsersService
import com.template.user.application.service.LogoutService
import com.template.user.application.service.RefreshTokenService
import com.template.user.application.service.UpdateUserService
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * User 유스케이스를 위한 Spring 설정.
 *
 * 트랜잭션은 TransactionConfig의 AOP를 통해 적용됩니다:
 * - UseCase.execute(): 예외 시 롤백하는 읽기-쓰기 트랜잭션
 * - QueryUseCase.execute(): 최적화를 위한 읽기 전용 트랜잭션
 *
 * 이를 통해 도메인 모듈이 프레임워크에 독립적으로 유지됩니다 (클린 헥사고날 아키텍처).
 *
 * @see com.template.service.config.TransactionConfig
 */
@Configuration
class UserServiceConfig {
    // ===========================================
    // 커맨드 유스케이스 (쓰기 작업)
    // ===========================================

    @Bean
    fun createUserUseCase(
        userRepository: UserRepositoryPort,
        eventPublisher: EventPublisher,
        passwordEncoder: PasswordEncoderPort,
    ): CreateUserUseCase = CreateUserService(userRepository, eventPublisher, passwordEncoder)

    @Bean
    fun updateUserUseCase(
        userRepository: UserRepositoryPort,
        eventPublisher: EventPublisher,
    ): UpdateUserUseCase = UpdateUserService(userRepository, eventPublisher)

    @Bean
    fun changeUserEmailUseCase(
        userRepository: UserRepositoryPort,
        eventPublisher: EventPublisher,
    ): ChangeUserEmailUseCase = ChangeUserEmailService(userRepository, eventPublisher)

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
    fun getUserByIdUseCase(userRepository: UserRepositoryPort): GetUserByIdUseCase = GetUserByIdService(userRepository)

    @Bean
    fun getUserByEmailUseCase(userRepository: UserRepositoryPort): GetUserByEmailUseCase = GetUserByEmailService(userRepository)

    @Bean
    fun getUsersUseCase(userRepository: UserRepositoryPort): GetUsersUseCase = GetUsersService(userRepository)

    // ===========================================
    // 인증 유스케이스
    // ===========================================

    @Bean
    fun authenticateUseCase(
        userRepository: UserRepositoryPort,
        passwordEncoder: PasswordEncoderPort,
        tokenProvider: TokenProviderPort,
        refreshTokenCache: RefreshTokenCachePort,
    ): AuthenticateUseCase = AuthenticateService(userRepository, passwordEncoder, tokenProvider, refreshTokenCache)

    @Bean
    fun refreshTokenUseCase(
        userRepository: UserRepositoryPort,
        tokenProvider: TokenProviderPort,
        refreshTokenCache: RefreshTokenCachePort,
    ): RefreshTokenUseCase = RefreshTokenService(userRepository, tokenProvider, refreshTokenCache)

    @Bean
    fun logoutUseCase(
        tokenProvider: TokenProviderPort,
        refreshTokenCache: RefreshTokenCachePort,
    ): LogoutUseCase = LogoutService(tokenProvider, refreshTokenCache)
}
