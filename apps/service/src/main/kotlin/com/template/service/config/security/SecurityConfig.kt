package com.template.service.config.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain

/**
 * Service 애플리케이션을 위한 Spring Security 설정.
 *
 * 현재 설정 (개발/템플릿용):
 * - 모든 엔드포인트 공개 접근 가능 (permitAll)
 * - REST API를 위한 CSRF 비활성화
 * - 무상태(Stateless) 세션 관리
 * - 테스트용 Basic 인증 사용 가능
 *
 * 프로덕션 설정에 포함되어야 할 항목:
 * - JWT 토큰 인증
 * - 적절한 CORS 설정
 * - Rate limiting
 * - 필요시 OAuth2/OIDC 통합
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
                    // 공개 엔드포인트
                    .requestMatchers("/actuator/health/**")
                    .permitAll()
                    .requestMatchers("/swagger-ui/**", "/v3/api-docs/**")
                    .permitAll()
                    // 필요에 따라 다른 엔드포인트에 인증 설정
                    // 현재는 개발을 위해 모든 접근 허용
                    .anyRequest()
                    .permitAll()
            }.httpBasic { } // 테스트용 Basic 인증 활성화
            .build()
}
