package com.bookmate.app.data.model

data class ApiResponse<T>(
    val success: Boolean,
    val data: T?,
    val message: String
)

data class UserDto(
    val id: Long,
    val username: String,
    val account: String? = null,
    val avatarUrl: String? = null,
    val bio: String? = null,
    val token: String? = null,
    val tags: String? = null,
    val role: String? = null
)

data class CaptchaChallengeDto(
    val captchaId: String,
    val captchaToken: String,
    val backgroundBase64: String,
    val sliderBase64: String,
    val sliderX: Int,
    val sliderY: Int,
    val sliderSize: Int,
    val backgroundWidth: Int,
    val backgroundHeight: Int,
    val expiresInSeconds: Long
)

data class LoginRequest(
    val account: String,
    val password: String,
    val captchaId: String,
    val captchaToken: String,
    val captchaCode: String
)

data class RegisterRequest(
    val username: String,
    val account: String,
    val password: String,
    val captchaId: String,
    val captchaToken: String,
    val captchaCode: String
)

data class ForgotPasswordRequest(
    val username: String,
    val account: String,
    val newPassword: String,
    val captchaId: String,
    val captchaToken: String,
    val captchaCode: String
)
