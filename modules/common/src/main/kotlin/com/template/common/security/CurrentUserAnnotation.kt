package com.template.common.security

/**
 * 컨트롤러 메서드에 현재 인증된 사용자를 주입하기 위한 어노테이션.
 *
 * [CurrentUserArgumentResolver]와 함께 작동하여
 * Spring Security의 SecurityContext에서 인증된 사용자를 해석합니다.
 *
 * 사용 예:
 * ```kotlin
 * @GetMapping("/me")
 * fun getMyProfile(@CurrentUserId userId: Long): UserResponse {
 *     return userService.getUser(userId)
 * }
 *
 * @PostMapping("/orders")
 * fun createOrder(
 *     @CurrentUserId userId: Long,
 *     @RequestBody request: CreateOrderRequest
 * ): OrderResponse {
 *     return orderService.create(userId, request)
 * }
 * ```
 *
 * 이 어노테이션은 다음을 지원합니다:
 * - `Long` 타입: 사용자 ID를 직접 주입
 * - `CurrentUser` 타입: 전체 CurrentUser 객체를 주입
 *
 * @property required true이면 인증된 사용자가 없을 때 예외를 발생시킵니다.
 *                    false이면 인증되지 않은 요청에 대해 null을 반환합니다.
 */
@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
annotation class CurrentUserId(
    val required: Boolean = true,
)

/**
 * 컨트롤러 메서드에 전체 CurrentUser 객체를 주입하기 위한 어노테이션.
 *
 * 사용 예:
 * ```kotlin
 * @GetMapping("/dashboard")
 * fun getDashboard(@AuthenticatedUser user: CurrentUser): DashboardResponse {
 *     if (user.hasRole("ADMIN")) {
 *         return adminDashboard()
 *     }
 *     return userDashboard(user.id)
 * }
 * ```
 *
 * @property required true이면 인증된 사용자가 없을 때 예외를 발생시킵니다.
 *                    false이면 인증되지 않은 요청에 대해 CurrentUser.ANONYMOUS를 반환합니다.
 */
@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
annotation class AuthenticatedUser(
    val required: Boolean = true,
)
