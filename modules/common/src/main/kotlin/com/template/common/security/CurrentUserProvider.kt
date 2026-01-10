package com.template.common.security

/**
 * 현재 인증된 사용자에 접근하기 위한 프로바이더 인터페이스.
 *
 * 이것은 다음을 가능하게 하는 프레임워크 독립적인 추상화입니다:
 * - JPA Auditing (AuditorAware)에서 현재 사용자 ID 획득
 * - Spring Security에 직접 의존하지 않고 서비스에서 현재 사용자 접근
 * - 모의 구현체를 사용한 테스팅
 *
 * 구현체:
 * - SecurityCurrentUserProvider: Spring Security 기반 (앱에서 사용)
 * - TestCurrentUserProvider: 테스트 시나리오용
 *
 * 사용 예:
 * ```kotlin
 * @Service
 * class MyService(private val currentUserProvider: CurrentUserProvider) {
 *     fun doSomething() {
 *         val user = currentUserProvider.getCurrentUser()
 *         // user.id, user.email 등 사용
 *     }
 * }
 * ```
 */
interface CurrentUserProvider {
    /**
     * 현재 인증된 사용자를 반환합니다.
     *
     * @return 인증된 사용자를 나타내는 CurrentUser,
     *         인증된 사용자가 없으면 CurrentUser.ANONYMOUS,
     *         시스템 작업의 경우 CurrentUser.SYSTEM
     */
    fun getCurrentUser(): CurrentUser

    /**
     * 현재 인증된 사용자의 ID를 반환합니다.
     *
     * JPA Auditing 및 사용자 ID만 필요한 다른 시나리오를 위한
     * 편의 메서드입니다.
     *
     * @return 사용자 ID, 인증된 사용자가 없으면 null
     */
    fun getCurrentUserId(): Long? = getCurrentUser().takeIf { !it.isAnonymous }?.id
}
