package com.bookmate.backend;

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