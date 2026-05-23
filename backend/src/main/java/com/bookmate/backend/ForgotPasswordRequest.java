package com.bookmate.backend;

public record ForgotPasswordRequest(String username, String account, String newPassword, String captchaId, String captchaToken, String captchaCode) {}
