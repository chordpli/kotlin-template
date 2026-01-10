package com.template.admin

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/**
 * Admin Portal 애플리케이션
 *
 * 사용자, 시스템 설정 및 모니터링을 관리하는 관리자 인터페이스입니다.
 * 메인 서비스와 별도의 포트(8081)에서 실행됩니다.
 */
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
class AdminApplication

fun main(args: Array<String>) {
    runApplication<AdminApplication>(*args)
}
