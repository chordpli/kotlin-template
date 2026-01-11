package com.template.infrastructure.config

import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.annotation.EnableScheduling

/**
 * 비동기 및 스케줄링 메서드 실행을 활성화하는 설정.
 *
 * @Async 어노테이션 지원 활성화 대상:
 * - 감사 이벤트 리스너
 * - 백그라운드 작업
 * - 비차단 작업
 *
 * @Scheduled 어노테이션 지원 활성화 대상:
 * - Outbox 패턴 이벤트 처리
 * - 주기적 정리 작업
 * - 재시도 메커니즘
 */
@Configuration
@EnableAsync
@EnableScheduling
class AsyncConfig
