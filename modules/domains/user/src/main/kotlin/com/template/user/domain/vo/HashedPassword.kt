package com.template.user.domain.vo

import com.template.core.domain.model.SingleValueObject

/**
 * 해시된 비밀번호 값 객체.
 *
 * Argon2id 또는 bcrypt로 해시된 비밀번호를 안전하게 래핑합니다.
 * toString()은 항상 [PROTECTED]를 반환하여 로그 노출을 방지합니다.
 */
@JvmInline
value class HashedPassword private constructor(
    override val value: String,
) : SingleValueObject<String> {
    companion object {
        private val ARGON2_PATTERN = Regex("^\\\$argon2(id|i|d)\\\$.*")
        private val BCRYPT_PATTERN = Regex("^\\\$2[aby]?\\\$\\d{2}\\\$.*")

        /**
         * 해시된 비밀번호 문자열로부터 HashedPassword를 생성합니다.
         * 반드시 이미 해시된 값이어야 합니다.
         */
        fun of(hashedValue: String): HashedPassword {
            require(hashedValue.isNotBlank()) { "Hashed password cannot be blank" }
            require(isValidHash(hashedValue)) {
                "Value does not appear to be a valid password hash"
            }
            return HashedPassword(hashedValue)
        }

        /**
         * 유효성 검사 없이 HashedPassword를 생성합니다.
         * 영속성 저장소에서 복원할 때만 사용하세요.
         */
        fun fromStorage(hashedValue: String): HashedPassword {
            require(hashedValue.isNotBlank()) { "Hashed password cannot be blank" }
            return HashedPassword(hashedValue)
        }

        /**
         * 테스트용 더미 HashedPassword를 생성합니다.
         */
        fun dummy(): HashedPassword = HashedPassword("\$argon2id\$v=19\$m=65536,t=3,p=4\$dummysalt\$dummyhash")

        /**
         * 주어진 문자열이 유효한 비밀번호 해시 형식인지 확인합니다.
         */
        fun isValidHash(value: String): Boolean = ARGON2_PATTERN.matches(value) || BCRYPT_PATTERN.matches(value)
    }

    override fun toString(): String = "[PROTECTED]"
}
