package com.bookmate.backend.dto;

/**
 * AchievementDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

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
