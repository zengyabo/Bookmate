package com.bookmate.backend;

import java.time.LocalDateTime;

public record ReviewDto(
    Long id,
    Long userId,
    String username,
    Long bookId,
    int rating,
    String content,
    String pros,
    String cons,
    String suitableFor,
    LocalDateTime createdAt
) {}
