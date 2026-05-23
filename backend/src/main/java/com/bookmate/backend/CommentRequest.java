package com.bookmate.backend;

public record CommentRequest(
        String content,
        Long userId,
        String authorName
) {}
