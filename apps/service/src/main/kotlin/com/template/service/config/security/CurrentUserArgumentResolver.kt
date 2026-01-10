package com.template.service.config.security

import com.template.common.exception.UnauthorizedException
import com.template.common.security.AuthenticatedUser
import com.template.common.security.CurrentUser
import com.template.common.security.CurrentUserId
import com.template.common.security.CurrentUserProvider
import org.springframework.core.MethodParameter
import org.springframework.stereotype.Component
import org.springframework.web.bind.support.WebDataBinderFactory
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.method.support.ModelAndViewContainer

/**
 * 컨트롤러에서 @CurrentUserId와 @AuthenticatedUser 어노테이션이 붙은 파라미터를 해석합니다.
 *
 * 사용 예시:
 * ```kotlin
 * @GetMapping("/me")
 * fun getMyProfile(@CurrentUserId userId: Long): UserResponse
 *
 * @PostMapping("/posts")
 * fun createPost(
 *     @CurrentUserId userId: Long,
 *     @RequestBody request: CreatePostRequest
 * ): PostResponse
 *
 * @GetMapping("/dashboard")
 * fun getDashboard(@AuthenticatedUser user: CurrentUser): DashboardResponse
 * ```
 */
@Component
class CurrentUserArgumentResolver(
    private val currentUserProvider: CurrentUserProvider,
) : HandlerMethodArgumentResolver {
    override fun supportsParameter(parameter: MethodParameter): Boolean =
        parameter.hasParameterAnnotation(CurrentUserId::class.java) ||
            parameter.hasParameterAnnotation(AuthenticatedUser::class.java)

    override fun resolveArgument(
        parameter: MethodParameter,
        mavContainer: ModelAndViewContainer?,
        webRequest: NativeWebRequest,
        binderFactory: WebDataBinderFactory?,
    ): Any? {
        val currentUser = currentUserProvider.getCurrentUser()
        val currentUserIdAnnotation = parameter.getParameterAnnotation(CurrentUserId::class.java)
        val authenticatedUserAnnotation = parameter.getParameterAnnotation(AuthenticatedUser::class.java)

        return when {
            currentUserIdAnnotation != null ->
                resolveUserId(currentUser, currentUserIdAnnotation.required, parameter)
            authenticatedUserAnnotation != null ->
                resolveUser(currentUser, authenticatedUserAnnotation.required)
            else -> null
        }
    }

    private fun resolveUserId(
        currentUser: CurrentUser,
        required: Boolean,
        parameter: MethodParameter,
    ): Long? {
        if (currentUser.isAnonymous) {
            if (required) {
                throw UnauthorizedException("Authentication required")
            }
            // nullable Long? 파라미터의 경우 null 반환
            return if (parameter.parameterType == Long::class.java) {
                throw UnauthorizedException("Authentication required for non-nullable parameter")
            } else {
                null
            }
        }
        return currentUser.id
    }

    private fun resolveUser(
        currentUser: CurrentUser,
        required: Boolean,
    ): CurrentUser {
        if (currentUser.isAnonymous && required) {
            throw UnauthorizedException("Authentication required")
        }
        return currentUser
    }
}
