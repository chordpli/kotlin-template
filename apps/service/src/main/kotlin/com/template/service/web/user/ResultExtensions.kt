package com.template.service.web.user

import com.template.common.result.Result
import com.template.user.domain.error.UserError
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import java.net.URI
import java.time.Instant

/**
 * REST 컨트롤러에서 Result 타입을 처리하기 위한 확장 함수들.
 *
 * Result<T, UserError>에서 ResponseEntity<T>로의 깔끔한 변환을 제공합니다.
 */

private const val ERROR_TYPE_BASE = "https://api.template.com/errors"

/**
 * Result를 ResponseEntity로 변환합니다.
 * 성공 시 지정된 상태와 함께 값을 반환합니다.
 * 실패 시 적절한 HTTP 상태와 함께 ProblemDetail을 반환합니다.
 */
fun <T> Result<T, UserError>.toResponseEntity(successStatus: HttpStatus = HttpStatus.OK): ResponseEntity<Any> =
    when (this) {
        is Result.Success -> ResponseEntity.status(successStatus).body(value)
        is Result.Failure -> ResponseEntity.status(error.toHttpStatus()).body(error.toProblemDetail())
    }

/**
 * 성공 값에 대한 매퍼와 함께 Result를 ResponseEntity로 변환합니다.
 */
fun <T, R> Result<T, UserError>.toResponseEntity(
    successStatus: HttpStatus = HttpStatus.OK,
    mapper: (T) -> R,
): ResponseEntity<Any> =
    when (this) {
        is Result.Success -> ResponseEntity.status(successStatus).body(mapper(value))
        is Result.Failure -> ResponseEntity.status(error.toHttpStatus()).body(error.toProblemDetail())
    }

/**
 * Result<Unit, UserError>를 성공 시 내용 없는 ResponseEntity로 변환합니다.
 */
fun Result<Unit, UserError>.toNoContentResponse(): ResponseEntity<Any> =
    when (this) {
        is Result.Success -> ResponseEntity.noContent().build()
        is Result.Failure -> ResponseEntity.status(error.toHttpStatus()).body(error.toProblemDetail())
    }

/**
 * UserError를 적절한 HTTP 상태 코드로 매핑합니다.
 */
fun UserError.toHttpStatus(): HttpStatus =
    when (this) {
        is UserError.NotFound -> HttpStatus.NOT_FOUND
        is UserError.NotFoundByEmail -> HttpStatus.NOT_FOUND
        is UserError.DuplicateEmail -> HttpStatus.CONFLICT
        is UserError.InvalidStatusTransition -> HttpStatus.UNPROCESSABLE_ENTITY
        is UserError.OperationNotAllowed -> HttpStatus.FORBIDDEN
        is UserError.ValidationError -> HttpStatus.BAD_REQUEST
    }

/**
 * UserError를 RFC 7807 ProblemDetail로 변환합니다.
 */
fun UserError.toProblemDetail(): ProblemDetail =
    ProblemDetail.forStatus(toHttpStatus()).apply {
        type = URI.create("$ERROR_TYPE_BASE/${toErrorType()}")
        title = toTitle()
        detail = message
        setProperty("errorCode", code)
        setProperty("timestamp", Instant.now())
    }

private fun UserError.toErrorType(): String =
    when (this) {
        is UserError.NotFound -> "user-not-found"
        is UserError.NotFoundByEmail -> "user-not-found"
        is UserError.DuplicateEmail -> "duplicate-email"
        is UserError.InvalidStatusTransition -> "invalid-status-transition"
        is UserError.OperationNotAllowed -> "operation-not-allowed"
        is UserError.ValidationError -> "validation-error"
    }

private fun UserError.toTitle(): String =
    when (this) {
        is UserError.NotFound -> "User Not Found"
        is UserError.NotFoundByEmail -> "User Not Found"
        is UserError.DuplicateEmail -> "Email Already Exists"
        is UserError.InvalidStatusTransition -> "Invalid Status Transition"
        is UserError.OperationNotAllowed -> "Operation Not Allowed"
        is UserError.ValidationError -> "Validation Error"
    }
