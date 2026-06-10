package com.bookmate.backend.dto;

/**
 * ReadingChallengeDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

public record ReadingChallengeDto(
    Long id,
    String title,
    String description,
    int targetBooks,
    int currentBooks,
    String startDate,
    String endDate,
    String category,
    String challengeType,
    boolean completed,
    int participantCount,
    boolean joined
) {}