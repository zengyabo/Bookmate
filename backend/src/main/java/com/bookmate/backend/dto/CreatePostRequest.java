package com.bookmate.backend.dto;

/**
 * CreatePostRequest - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

public record CreatePostRequest(
        Long userId,
        String authorName,
        Long bookId,
        String content
) {}
