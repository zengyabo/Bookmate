package com.bookmate.backend.dto;

/**
 * NotificationDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

import java.time.LocalDateTime;

public record NotificationDto(
        Long id,
        Long userId,
        String type,
        String content,
        Long fromUserId,
        String fromUserName,
        String fromUserAvatar,
        String relatedType,
        Long relatedId,
        LocalDateTime createdAt,
        Boolean isRead
) {}
