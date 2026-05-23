package com.bookmate.backend;

import java.time.LocalDateTime;

public record NotificationDto(
        Long id,
        Long userId,
        String type,
        String content,
        Long fromUserId,
        String relatedType,
        Long relatedId,
        LocalDateTime createdAt,
        Boolean isRead
) {}
