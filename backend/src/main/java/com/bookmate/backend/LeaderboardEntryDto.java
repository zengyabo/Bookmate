package com.bookmate.backend;

public record LeaderboardEntryDto(
    Long userId,
    String username,
    String avatarUrl,
    int rank,
    long score,
    int booksRead,
    int minutesRead
) {}
