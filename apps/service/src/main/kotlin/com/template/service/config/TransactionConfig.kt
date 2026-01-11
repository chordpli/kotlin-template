package com.template.service.config

import com.template.core.application.port.input.QueryUseCase
import com.template.core.application.port.input.UseCase
import org.springframework.aop.Advisor
import org.springframework.aop.aspectj.AspectJExpressionPointcut
import org.springframework.aop.support.DefaultPointcutAdvisor
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.transaction.TransactionManager
import org.springframework.transaction.interceptor.MatchAlwaysTransactionAttributeSource
import org.springframework.transaction.interceptor.RollbackRuleAttribute
import org.springframework.transaction.interceptor.RuleBasedTransactionAttribute
import org.springframework.transaction.interceptor.TransactionInterceptor

/**
 * Use Case를 위한 AOP 기반 트랜잭션 설정.
 *
 * 이 설정은 apps 레이어에서 트랜잭션을 적용하여 도메인 모듈이
 * 프레임워크에 독립적으로 유지되도록 합니다 (클린 헥사고날 아키텍처).
 *
 * 트랜잭션 규칙:
 * - UseCase.execute(): 모든 예외에서 롤백하는 읽기-쓰기 트랜잭션
 * - QueryUseCase.execute(): 쿼리 최적화를 위한 읽기 전용 트랜잭션
 */
@Configuration
class TransactionConfig {
    /**
     * 커맨드 유스케이스(쓰기 작업)를 위한 트랜잭션 인터셉터.
     * 모든 예외에서 롤백하는 읽기-쓰기 트랜잭션을 적용합니다.
     */
    @Bean
    fun commandTransactionInterceptor(transactionManager: TransactionManager): TransactionInterceptor {
        val txAttribute =
            RuleBasedTransactionAttribute().apply {
                rollbackRules = listOf(RollbackRuleAttribute(Exception::class.java))
            }

        val source =
            MatchAlwaysTransactionAttributeSource().apply {
                setTransactionAttribute(txAttribute)
            }

        return TransactionInterceptor(transactionManager, source)
    }

    /**
     * 쿼리 유스케이스(읽기 작업)를 위한 트랜잭션 인터셉터.
     * 더 나은 성능을 위해 읽기 전용 트랜잭션을 적용합니다.
     */
    @Bean
    fun queryTransactionInterceptor(transactionManager: TransactionManager): TransactionInterceptor {
        val txAttribute =
            RuleBasedTransactionAttribute().apply {
                isReadOnly = true
            }

        val source =
            MatchAlwaysTransactionAttributeSource().apply {
                setTransactionAttribute(txAttribute)
            }

        return TransactionInterceptor(transactionManager, source)
    }

    /**
     * 커맨드 유스케이스를 위한 어드바이저.
     * UseCase 인터페이스를 구현하는 모든 클래스에 매칭됩니다.
     */
    @Bean
    fun commandTransactionAdvisor(commandTransactionInterceptor: TransactionInterceptor): Advisor {
        val pointcut =
            AspectJExpressionPointcut().apply {
                expression = "execution(* ${UseCase::class.java.name}.execute(..))"
            }
        return DefaultPointcutAdvisor(pointcut, commandTransactionInterceptor)
    }

    /**
     * 쿼리 유스케이스를 위한 어드바이저.
     * QueryUseCase 인터페이스를 구현하는 모든 클래스에 매칭됩니다.
     */
    @Bean
    fun queryTransactionAdvisor(queryTransactionInterceptor: TransactionInterceptor): Advisor {
        val pointcut =
            AspectJExpressionPointcut().apply {
                expression = "execution(* ${QueryUseCase::class.java.name}.execute(..))"
            }
        return DefaultPointcutAdvisor(pointcut, queryTransactionInterceptor)
    }
}
