package com.bookmate.backend;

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
