package com.bookmate.backend;

public record LoginRequest(String account, String password, String captchaId, String captchaToken, String captchaCode) {}
