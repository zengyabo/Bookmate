package com.bookmate.backend;

import java.time.LocalDateTime;

public record PostDto(
        Long id,
        Long userId,
        String authorName,
        Long bookId,
        String content,
        String aiSummary,
        int likes,
        int comments,
        LocalDateTime createdAt,
        String authorAvatarUrl
) {}
