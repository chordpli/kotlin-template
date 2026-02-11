package com.template.service.web.user.dto

import com.template.user.domain.vo.UserStatus
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant

/**
 * 사용자 응답 DTO.
 *
 * TODO: PII 마스킹 적용 (C-06 요구사항)
 * 프로덕션 전환 시 아래와 같이 마스킹 처리 필요:
 *   email = MaskingUtils.maskEmail(user.email.value),        // "te***@example.com"
 *   firstName = MaskingUtils.maskName(user.name.firstName),  // "G**g"
 *   lastName = MaskingUtils.maskName(user.name.lastName),    // "H**g"
 * MaskingUtils는 com.template.common.security.MaskingUtils에 구현되어 있음.
 * 마스킹 여부를 API별로 분기하려면 UserResponse / UserMaskedResponse로 분리 권장.
 */
data class UserResponse(
    @Schema(description = "사용자 고유 ID (TSID)", example = "4958203058291")
    val id: Long,
    @Schema(description = "이메일 주소", example = "user@example.com")
    val email: String,
    @Schema(description = "이름 (First Name)", example = "Gildong")
    val firstName: String,
    @Schema(description = "성 (Last Name)", example = "Hong")
    val lastName: String,
    @Schema(description = "전체 이름", example = "Gildong Hong")
    val fullName: String,
    @Schema(description = "계정 상태", example = "ACTIVE")
    val status: UserStatus,
    @Schema(description = "마지막 로그인 시간", example = "2024-01-28T10:00:00Z")
    val lastLoginAt: Instant?,
    @Schema(description = "계정 생성 시간", example = "2024-01-01T09:00:00Z")
    val createdAt: Instant,
)

/**
 * 사용자 생성 요청 DTO.
 */
data class CreateUserRequest(
    @Schema(description = "이메일 주소", example = "newuser@example.com")
    @field:NotBlank(message = "이메일은 필수입니다.")
    @field:Email(message = "올바른 이메일 형식이 아닙니다.")
    val email: String,
    @Schema(description = "비밀번호", example = "SecureP@ss1!")
    @field:NotBlank(message = "비밀번호는 필수입니다.")
    @field:Size(min = 8, max = 100, message = "비밀번호는 8~100자여야 합니다.")
    val password: String,
    @Schema(description = "이름 (First Name)", example = "Gildong")
    @field:NotBlank(message = "이름은 필수입니다.")
    @field:Size(min = 1, max = 50, message = "이름은 1~50자여야 합니다.")
    val firstName: String,
    @Schema(description = "성 (Last Name)", example = "Hong")
    @field:NotBlank(message = "성은 필수입니다.")
    @field:Size(min = 1, max = 50, message = "성은 1~50자여야 합니다.")
    val lastName: String,
)

/**
 * 사용자 정보 수정 요청 DTO.
 */
data class UpdateUserRequest(
    @Schema(description = "이름 (First Name)", example = "Gildong")
    @field:NotBlank(message = "이름은 필수입니다.")
    @field:Size(min = 1, max = 50, message = "이름은 1~50자여야 합니다.")
    val firstName: String,
    @Schema(description = "성 (Last Name)", example = "Hong")
    @field:NotBlank(message = "성은 필수입니다.")
    @field:Size(min = 1, max = 50, message = "성은 1~50자여야 합니다.")
    val lastName: String,
)

/**
 * 사용자 이메일 변경 요청 DTO.
 */
data class ChangeEmailRequest(
    @Schema(description = "새로운 이메일 주소", example = "changed@example.com")
    @field:NotBlank(message = "이메일은 필수입니다.")
    @field:Email(message = "올바른 이메일 형식이 아닙니다.")
    val email: String,
)
