package com.bookmate.backend.dto;

/**
 * BookGroupDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

public record BookGroupDto(
    Long id,
    String name,
    String description,
    String coverUrl,
    int memberCount,
    String currentBook,
    String status
) {}
