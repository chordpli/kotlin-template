package com.template.admin.config.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain

/**
 * Admin 애플리케이션을 위한 Spring Security 설정입니다.
 *
 * 현재 설정 (개발/템플릿):
 * - 모든 엔드포인트가 공개적으로 접근 가능 (permitAll)
 * - REST API를 위해 CSRF 비활성화
 * - Stateless 세션 관리
 * - 테스트를 위한 Basic 인증 활성화
 *
 * 프로덕션 설정에는 다음이 포함되어야 합니다:
 * - JWT 토큰 인증
 * - Admin 전용 접근 제어
 * - IP 화이트리스트
 * - Audit 로깅
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
class SecurityConfig {
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain =
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                auth
                    // 헬스 체크 엔드포인트
                    .requestMatchers("/actuator/health/**")
                    .permitAll()
                    .requestMatchers("/swagger-ui/**", "/v3/api-docs/**")
                    .permitAll()
                    // 프로덕션에서는 모든 다른 엔드포인트에 ADMIN 역할 필요
                    // .anyRequest().hasRole("ADMIN")
                    .anyRequest()
                    .permitAll()
            }.httpBasic { }
            .build()
}
