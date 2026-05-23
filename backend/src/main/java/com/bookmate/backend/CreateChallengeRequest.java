package com.bookmate.backend;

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