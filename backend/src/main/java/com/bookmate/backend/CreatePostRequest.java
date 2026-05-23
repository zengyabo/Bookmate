package com.bookmate.backend;

public record CreatePostRequest(
        Long userId,
        String authorName,
        Long bookId,
        String content
) {}
