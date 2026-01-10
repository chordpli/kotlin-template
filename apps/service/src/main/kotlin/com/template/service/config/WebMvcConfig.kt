package com.template.service.config

import com.template.service.config.security.CurrentUserArgumentResolver
import org.springframework.context.annotation.Configuration
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

/**
 * Service 애플리케이션을 위한 Web MVC 설정.
 *
 * 커스텀 아규먼트 리졸버 등록:
 * - CurrentUserArgumentResolver: @CurrentUserId와 @AuthenticatedUser를 해석
 */
@Configuration
class WebMvcConfig(
    private val currentUserArgumentResolver: CurrentUserArgumentResolver,
) : WebMvcConfigurer {
    override fun addArgumentResolvers(resolvers: MutableList<HandlerMethodArgumentResolver>) {
        resolvers.add(currentUserArgumentResolver)
    }
}
