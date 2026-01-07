package com.template.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.domain.AuditorAware
import org.springframework.data.jpa.repository.config.EnableJpaAuditing
import java.util.Optional
import java.util.UUID

/**
 * JPA configuration with auditing support.
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
class JpaConfig {
    /**
     * Provides the current auditor (user) for JPA auditing.
     *
     * In a real application, this would retrieve the current user from
     * the security context. For now, returns an empty optional.
     */
    @Bean
    fun auditorAware(): AuditorAware<UUID> =
        AuditorAware {
            // In a real app: SecurityContextHolder.getContext().authentication...
            Optional.empty()
        }
}
