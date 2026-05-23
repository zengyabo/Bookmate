package com.bookmate.backend;

import java.time.LocalDateTime;

public record AchievementDto(
    Long id,
    String name,
    String description,
    String iconUrl,
    String category,
    int thresholdValue,
    String thresholdUnit,
    boolean unlocked,
    LocalDateTime unlockedAt
) {}
