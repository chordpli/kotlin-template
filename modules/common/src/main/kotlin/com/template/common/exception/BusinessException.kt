package com.template.common.exception

/**
 * Base exception for all business logic exceptions.
 *
 * Use sealed classes for domain-specific exceptions to enable exhaustive when matching.
 */
open class BusinessException(
    val errorCode: String,
    override val message: String,
    override val cause: Throwable? = null,
) : RuntimeException(message, cause)

/**
 * Exception for entity not found scenarios.
 */
class EntityNotFoundException(
    entityName: String,
    identifier: Any,
) : BusinessException(
    errorCode = "ENTITY_NOT_FOUND",
    message = "$entityName not found with identifier: $identifier",
)

/**
 * Exception for validation failures.
 */
class ValidationException(
    message: String,
    val violations: List<String> = emptyList(),
) : BusinessException(
    errorCode = "VALIDATION_ERROR",
    message = message,
)

/**
 * Exception for duplicate entity scenarios.
 */
class DuplicateEntityException(
    entityName: String,
    field: String,
    value: Any,
) : BusinessException(
    errorCode = "DUPLICATE_ENTITY",
    message = "$entityName with $field '$value' already exists",
)

/**
 * Exception for unauthorized access.
 */
class UnauthorizedException(
    message: String = "Unauthorized access",
) : BusinessException(
    errorCode = "UNAUTHORIZED",
    message = message,
)

/**
 * Exception for forbidden operations.
 */
class ForbiddenException(
    message: String = "Operation forbidden",
) : BusinessException(
    errorCode = "FORBIDDEN",
    message = message,
)
