package com.template.service

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

@SpringBootApplication(
    scanBasePackages = ["com.template"],
)
@EnableJpaRepositories(
    basePackages = ["com.template"],
)
@EntityScan(
    basePackages = ["com.template"],
)
@ConfigurationPropertiesScan(
    basePackages = ["com.template"],
)
class ServiceApplication

fun main(args: Array<String>) {
    runApplication<ServiceApplication>(*args)
}
