package com.bookmate.backend;

public record CaptchaChallengeDto(
        String captchaId,
        String captchaToken,
        String backgroundBase64,
        String sliderBase64,
        int sliderX,
        int sliderY,
        int sliderSize,
        int backgroundWidth,
        int backgroundHeight,
        long expiresInSeconds
) {}
