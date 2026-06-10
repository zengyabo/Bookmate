package com.bookmate.backend.dto;

/**
 * BookshelfItemDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

public record BookshelfItemDto(Long userId, Long bookId, String title, String coverUrl, int progress, int currentPage, String status) {}
