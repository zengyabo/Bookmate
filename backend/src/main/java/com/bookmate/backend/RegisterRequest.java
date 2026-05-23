package com.bookmate.backend;

public record RegisterRequest(String username, String account, String password, String captchaId, String captchaToken, String captchaCode) {}
