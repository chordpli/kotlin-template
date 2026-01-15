package com.template.jpa.config

import com.template.common.security.CurrentUser
import com.template.common.security.CurrentUserProvider
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.domain.AuditorAware
import org.springframework.data.jpa.repository.config.EnableJpaAuditing
import java.util.Optional

/**
 * JPA 감사 기능 설정.
 *
 * CurrentUserProvider 추상화를 사용하여 감사 필드(@CreatedBy, @LastModifiedBy)를
 * 자동으로 채우는 기능을 활성화합니다.
 *
 * 이 설정은 프레임워크에 독립적입니다 - 실제 사용자 해석은
 * Spring Security 통합과 함께 애플리케이션 레이어에서 구현된
 * CurrentUserProvider에 위임됩니다.
 *
 * 필수 빈:
 * - CurrentUserProvider: 애플리케이션에서 제공해야 함
 *
 * 감사 필드:
 * - @CreatedDate, @LastModifiedDate: JPA에 의해 자동으로 채워짐
 * - @CreatedBy, @LastModifiedBy: CurrentUserProvider를 사용하는 AuditorAware를 통해 채워짐
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
class JpaAuditingConfig {
    /**
     * CurrentUserProvider에 위임하는 AuditorAware 구현체.
     *
     * @CreatedBy와 @LastModifiedBy 필드에 현재 사용자의 ID를 반환합니다.
     * CurrentUserProvider가 없거나 인증된 사용자가 없는 경우
     * SYSTEM 사용자 ID를 반환합니다.
     */
    @Bean
    fun auditorAware(currentUserProvider: Optional<CurrentUserProvider>): AuditorAware<Long> =
        AuditorAware {
            currentUserProvider
                .map { it.getCurrentUserId() ?: CurrentUser.SYSTEM.id }
                .or { Optional.of(CurrentUser.SYSTEM.id) }
        }
}
