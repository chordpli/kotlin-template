package com.template.admin.config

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
    fun allAdminApi(): GroupedOpenApi =
        GroupedOpenApi
            .builder()
            .group("0. All Admin APIs")
            .displayName("All Admin APIs")
            .packagesToScan("com.template.admin.web")
            .build()

    @Bean
    fun userAdminApi(): GroupedOpenApi =
        GroupedOpenApi
            .builder()
            .group("1. User Admin API")
            .displayName("User Admin - User Management")
            .packagesToScan("com.template.admin.web.user")
            .build()

    @Bean
    fun auditAdminApi(): GroupedOpenApi =
        GroupedOpenApi
            .builder()
            .group("2. Audit Admin API")
            .displayName("Audit Admin - Audit Logs")
            .packagesToScan("com.template.admin.web.audit")
            .build()

    @Bean
    fun systemApi(): GroupedOpenApi =
        GroupedOpenApi
            .builder()
            .group("9. System")
            .displayName("System - Health Check & Debug")
            .packagesToExclude("com.template.admin.web.user", "com.template.admin.web.audit")
            .packagesToScan("com.template.admin.web")
            .build()

    private fun apiInfo(): Info =
        Info()
            .title("Kotlin Template Admin API")
            .description(
                """
                |## Kotlin Template Admin API
                |
                |Hexagonal Architecture 기반 관리자 API
                |
                |### User Admin API
                |- 사용자 관리
                |- 사용자 상태 변경
                |
                |### Audit Admin API
                |- 감사 로그 조회
                |- 시스템 활동 추적
                |
                |### System API
                |- 헬스 체크
                |- 시스템 상태 모니터링
                """.trimMargin(),
            ).version("1.0.0")
            .contact(
                Contact()
                    .name("Template Team")
                    .email("admin@example.com"),
            ).license(
                License()
                    .name("MIT")
                    .url("https://opensource.org/licenses/MIT"),
            )

    private fun servers(): List<Server> =
        when (activeProfile) {
            "prod" ->
                listOf(
                    Server().url("https://admin.template.com").description("Production Server"),
                )
            "dev" ->
                listOf(
                    Server().url("https://admin.dev.template.com").description("Development Server"),
                    Server().url("http://localhost:8081").description("Local Development"),
                )
            else ->
                listOf(
                    Server().url("http://localhost:8081").description("Local Development"),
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
