package com.template.service.config

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.info.License
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {
    @Bean
    fun openAPI(): OpenAPI =
        OpenAPI()
            .info(
                Info()
                    .title("Kotlin Template API")
                    .description("Hexagonal Architecture Template with Spring Boot")
                    .version("v1.0.0")
                    .contact(
                        Contact()
                            .name("Template Team")
                            .email("template@example.com"),
                    ).license(
                        License()
                            .name("MIT")
                            .url("https://opensource.org/licenses/MIT"),
                    ),
            )
}
