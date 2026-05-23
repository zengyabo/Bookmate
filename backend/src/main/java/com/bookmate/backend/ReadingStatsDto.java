package com.bookmate.backend;

public record ReadingStatsDto(
        Long userId,
        Integer totalBooksRead,
        Integer totalPagesRead,
        Integer totalMinutesRead,
        Integer currentStreak,
        Integer longestStreak
) {}