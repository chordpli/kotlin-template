package com.template.common.web

import com.template.common.error.DomainError
import com.template.common.result.Result
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import java.net.URI
import java.time.Instant

private const val ERROR_TYPE_BASE = "https://api.template.com/errors"

/**
 * Result를 ResponseEntity로 변환합니다.
 *
 * Result 타입을 ResponseEntity로 변환하는 확장 함수입니다.
 * DomainErrorMapper를 사용하여 오류 처리를 수행하며,
 * Result<T, E>를 ResponseEntity로 깔끔하고 함수형으로 변환합니다.
 *
 * 성공 시 지정된 상태 코드와 함께 값을 반환합니다.
 * 실패 시 적절한 HTTP 상태 코드와 함께 ProblemDetail을 반환합니다.
 */
fun <T, E : DomainError> Result<T, E>.toResponseEntity(
    mapper: DomainErrorMapper<E>,
    successStatus: HttpStatus = HttpStatus.OK,
): ResponseEntity<Any> =
    when (this) {
        is Result.Success -> ResponseEntity.status(successStatus).body(value)
        is Result.Failure -> {
            val status = mapper.toHttpStatus(error)
            ResponseEntity.status(status).body(error.toProblemDetail(mapper))
        }
    }

/**
 * 성공 케이스에 대한 값 매퍼와 함께 Result를 ResponseEntity로 변환합니다.
 */
fun <T, R, E : DomainError> Result<T, E>.toResponseEntity(
    mapper: DomainErrorMapper<E>,
    successStatus: HttpStatus = HttpStatus.OK,
    valueMapper: (T) -> R,
): ResponseEntity<Any> =
    when (this) {
        is Result.Success -> ResponseEntity.status(successStatus).body(valueMapper(value))
        is Result.Failure -> {
            val status = mapper.toHttpStatus(error)
            ResponseEntity.status(status).body(error.toProblemDetail(mapper))
        }
    }

/**
 * Result<Unit, E>를 성공 시 본문 없는 ResponseEntity로 변환합니다.
 */
fun <E : DomainError> Result<Unit, E>.toNoContentResponse(mapper: DomainErrorMapper<E>): ResponseEntity<Any> =
    when (this) {
        is Result.Success -> ResponseEntity.noContent().build()
        is Result.Failure -> {
            val status = mapper.toHttpStatus(error)
            ResponseEntity.status(status).body(error.toProblemDetail(mapper))
        }
    }

/**
 * DomainError를 RFC 7807 ProblemDetail로 변환합니다.
 */
fun <E : DomainError> E.toProblemDetail(mapper: DomainErrorMapper<E>): ProblemDetail =
    ProblemDetail.forStatus(mapper.toHttpStatus(this)).apply {
        type = URI.create("$ERROR_TYPE_BASE/${mapper.toErrorType(this@toProblemDetail)}")
        title = mapper.toTitle(this@toProblemDetail)
        detail = message
        setProperty("errorCode", code)
        setProperty("timestamp", Instant.now())
    }
