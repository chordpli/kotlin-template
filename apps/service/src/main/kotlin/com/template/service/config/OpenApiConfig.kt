package com.template.service.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.info.License
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import io.swagger.v3.oas.models.servers.Server
import org.springdoc.core.models.GroupedOpenApi
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {
    @Value("\${spring.profiles.active:local}")
    private lateinit var activeProfile: String

    @Bean
    fun openAPI(): OpenAPI =
        OpenAPI()
            .info(apiInfo())
            .servers(servers())
            .components(securityComponents())
            .addSecurityItem(SecurityRequirement().addList("Bearer Authentication"))

    @Bean
    fun allApi(): GroupedOpenApi =
        GroupedOpenApi
            .builder()
            .group("0. All APIs")
            .displayName("All APIs")
            .packagesToScan("com.template.service.web")
            .build()

    @Bean
    fun userApi(): GroupedOpenApi =
        GroupedOpenApi
            .builder()
            .group("1. User API")
            .displayName("User - User Management")
            .packagesToScan("com.template.service.web.user")
            .build()

    @Bean
    fun systemApi(): GroupedOpenApi =
        GroupedOpenApi
            .builder()
            .group("9. System")
            .displayName("System - Health Check & Debug")
            .packagesToExclude("com.template.service.web.user")
            .packagesToScan("com.template.service.web")
            .build()

    private fun apiInfo(): Info =
        Info()
            .title("Kotlin Template Service API")
            .description(
                """
                |## Kotlin Template Service API
                |
                |Hexagonal Architecture 기반 서비스 API
                |
                |### User API
                |- 사용자 생성/조회/수정/삭제
                |- 사용자 인증/인가
                |
                |### System API
                |- 헬스 체크
                |- 시스템 상태 모니터링
                """.trimMargin(),
            ).version("1.0.0")
            .contact(
                Contact()
                    .name("Template Team")
                    .email("template@example.com"),
            ).license(
                License()
                    .name("MIT")
                    .url("https://opensource.org/licenses/MIT"),
            )

    private fun servers(): List<Server> =
        when (activeProfile) {
            "prod" ->
                listOf(
                    Server().url("https://api.template.com").description("Production Server"),
                )
            "dev" ->
                listOf(
                    Server().url("https://api.dev.template.com").description("Development Server"),
                    Server().url("http://localhost:8080").description("Local Development"),
                )
            else ->
                listOf(
                    Server().url("http://localhost:8080").description("Local Development"),
                )
        }

    private fun securityComponents(): Components =
        Components()
            .addSecuritySchemes(
                "Bearer Authentication",
                SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .description("JWT Access Token을 입력하세요"),
            )
}
