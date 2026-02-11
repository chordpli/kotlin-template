package com.template.common.security

/**
 * 개인정보 마스킹 유틸리티.
 *
 * API 응답에서 민감한 정보를 마스킹하여 반환합니다.
 */
object MaskingUtils {
    /**
     * 이메일 마스킹.
     * 예: "test@example.com" → "te***@example.com"
     */
    fun maskEmail(email: String): String {
        val atIndex = email.indexOf('@')
        if (atIndex <= 0) return "***"

        val localPart = email.substring(0, atIndex)
        val domain = email.substring(atIndex)

        return "${localPart.take(2)}***$domain"
    }

    /**
     * 전화번호 마스킹.
     * 예: "010-1234-5678" → "010-****-5678"
     */
    fun maskPhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        if (digits.length < 4) return "****"

        return when {
            digits.length >= 10 -> {
                val prefix = digits.take(3)
                val suffix = digits.takeLast(4)
                "$prefix-****-$suffix"
            }
            else -> "${digits.take(2)}****${digits.takeLast(2)}"
        }
    }

    /**
     * 이름 마스킹.
     * 예: "홍길동" → "홍*동", "John" → "J**n"
     */
    fun maskName(name: String): String =
        when {
            name.length <= 1 -> "*"
            name.length == 2 -> "${name.first()}*"
            else -> "${name.first()}${"*".repeat(name.length - 2)}${name.last()}"
        }
}
