package com.bookmate.backend.dto;

/**
 * LeaderboardEntryDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

public record LeaderboardEntryDto(
    Long userId,
    String username,
    String avatarUrl,
    int rank,
    long score,
    int booksRead,
    int minutesRead
) {}
