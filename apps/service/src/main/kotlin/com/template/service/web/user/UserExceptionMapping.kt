package com.template.service.web.user

import com.template.common.exception.DuplicateEntityException
import com.template.common.exception.EntityNotFoundException
import com.template.common.exception.ForbiddenException
import com.template.common.exception.InvalidStateException
import com.template.common.exception.ValidationException
import com.template.common.result.Result
import com.template.user.domain.error.UserError

/**
 * Result 타입의 값을 가져오거나, 실패 시 도메인 에러를 적절한 예외로 변환하여 던집니다.
 * 이 예외들은 GlobalExceptionHandler에 의해 처리됩니다.
 */
fun <T> Result<T, UserError>.getOrThrow(): T {
    return when (this) {
        is Result.Success -> value
        is Result.Failure -> throw error.toException()
    }
}

/**
 * UserError를 적절한 RuntimeException으로 변환합니다.
 */
private fun UserError.toException(): RuntimeException {
    return when (this) {
        is UserError.NotFound -> EntityNotFoundException("User", userId.value, message)
        is UserError.NotFoundByEmail -> EntityNotFoundException("User", email.value, message)
        is UserError.DuplicateEmail -> DuplicateEntityException("User", "email", email.value)
        is UserError.InvalidStatusTransition -> InvalidStateException(message, currentStatus.name, targetStatus.name)
        is UserError.OperationNotAllowed -> ForbiddenException(message)
        is UserError.ValidationError -> ValidationException(message, listOf(field))
    }
}