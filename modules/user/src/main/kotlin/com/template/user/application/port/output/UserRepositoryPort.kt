package com.template.user.application.port.output

import com.template.core.application.port.output.Repository
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId

/**
 * Output port (driven port) for user persistence.
 *
 * This is the repository contract that the application layer expects.
 * Infrastructure adapters implement this interface.
 */
interface UserRepositoryPort : Repository<User, UserId> {

    /**
     * Finds a user by email address.
     */
    fun findByEmail(email: Email): User?

    /**
     * Checks if a user with the given email exists.
     */
    fun existsByEmail(email: Email): Boolean
}
