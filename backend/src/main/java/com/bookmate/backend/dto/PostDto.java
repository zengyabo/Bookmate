package com.bookmate.backend.dto;

/**
 * PostDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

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
