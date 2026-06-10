package com.bookmate.backend.dto;

/**
 * CreateChallengeRequest - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

public record CreateChallengeRequest(
    String title,
    String description,
    int targetBooks,
    String startDate,
    String endDate,
    String category,
    String challengeType,
    Long creatorId
) {}