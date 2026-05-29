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

data class LoginRequest(
    val account: String,
    val password: String
)

data class RegisterRequest(
    val username: String,
    val account: String,
    val password: String
)

data class ForgotPasswordRequest(
    val username: String,
    val account: String,
    val newPassword: String
)
