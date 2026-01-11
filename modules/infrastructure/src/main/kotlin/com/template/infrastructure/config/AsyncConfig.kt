package com.template.infrastructure.config

import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.annotation.EnableScheduling

/**
 * Configuration to enable asynchronous and scheduled method execution.
 *
 * Enables @Async annotation support for:
 * - Audit event listeners
 * - Background tasks
 * - Non-blocking operations
 *
 * Enables @Scheduled annotation support for:
 * - Outbox pattern event processing
 * - Periodic cleanup tasks
 * - Retry mechanisms
 */
@Configuration
@EnableAsync
@EnableScheduling
class AsyncConfig
