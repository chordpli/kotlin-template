package com.template.service.config.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

/**
 * Service 애플리케이션을 위한 Spring Security 설정.
 *
 * - JWT 토큰 인증 (JwtAuthenticationFilter)
 * - REST API를 위한 CSRF 비활성화
 * - 무상태(Stateless) 세션 관리
 * - 인증 없이 접근 가능한 공개 엔드포인트 명시
 *
 * 현재는 개발 단계이므로 anyRequest().permitAll()로 설정.
 * 프로덕션 전환 시 anyRequest().authenticated()로 변경 필요.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
class SecurityConfig(
    private val jwtAuthenticationFilter: JwtAuthenticationFilter,
) {
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain =
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                auth
                    // 인증 엔드포인트 (로그인, 토큰 갱신, 회원가입)
                    .requestMatchers("/api/v1/auth/login", "/api/v1/auth/refresh")
                    .permitAll()
                    // 인프라 엔드포인트
                    .requestMatchers("/actuator/health/**")
                    .permitAll()
                    // API 문서
                    .requestMatchers("/swagger-ui/**", "/v3/api-docs/**")
                    .permitAll()
                    // TODO: 프로덕션 전환 시 .anyRequest().authenticated()로 변경
                    .anyRequest()
                    .permitAll()
            }.addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter::class.java,
            ).build()
}
