package com.bookmate.backend.dto;

/**
 * BookmarkNoteRequest - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

public record BookmarkNoteRequest(
        Long userId,
        Long bookId,
        String bookTitle,
        String content,
        String note,
        Integer page,
        String type
) {}
