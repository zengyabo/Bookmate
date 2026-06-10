package com.bookmate.backend.dto;

/**
 * ReviewDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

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
