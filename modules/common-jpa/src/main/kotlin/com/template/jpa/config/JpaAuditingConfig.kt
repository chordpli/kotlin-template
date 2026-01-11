package com.template.jpa.config

import com.template.common.security.CurrentUser
import com.template.common.security.CurrentUserProvider
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.domain.AuditorAware
import org.springframework.data.jpa.repository.config.EnableJpaAuditing
import java.util.Optional

/**
 * JPA Auditing configuration.
 *
 * Enables automatic population of audit fields (@CreatedBy, @LastModifiedBy)
 * using the CurrentUserProvider abstraction.
 *
 * This configuration is framework-agnostic - the actual user resolution
 * is delegated to CurrentUserProvider which is implemented in the application
 * layer with Spring Security integration.
 *
 * Required Bean:
 * - CurrentUserProvider: Must be provided by the application
 *
 * Audit Fields:
 * - @CreatedDate, @LastModifiedDate: Populated automatically by JPA
 * - @CreatedBy, @LastModifiedBy: Populated via AuditorAware using CurrentUserProvider
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
class JpaAuditingConfig {
    /**
     * AuditorAware implementation that delegates to CurrentUserProvider.
     *
     * Returns the current user's ID for @CreatedBy and @LastModifiedBy fields.
     * If no CurrentUserProvider is available or no user is authenticated,
     * returns the SYSTEM user ID.
     */
    @Bean
    fun auditorAware(currentUserProvider: Optional<CurrentUserProvider>): AuditorAware<Long> =
        AuditorAware {
            currentUserProvider
                .map { it.getCurrentUserId() ?: CurrentUser.SYSTEM.id }
                .or { Optional.of(CurrentUser.SYSTEM.id) }
        }
}
