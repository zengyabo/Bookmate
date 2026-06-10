package com.bookmate.backend.dto;

/**
 * CommentDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

import java.time.LocalDateTime;

public record CommentDto(
    Long id,
    Long postId,
    Long userId,
    String authorName,
    String content,
    Long parentId,
    LocalDateTime createdAt,
    int likes,
    String authorAvatarUrl
) {}
