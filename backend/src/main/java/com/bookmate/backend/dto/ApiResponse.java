package com.bookmate.backend.dto;

/**
 * ApiResponse - BookMate 后端组件
 */

import java.time.LocalDateTime;

public record ApiResponse<T>(boolean success, T data, String message, LocalDateTime timestamp) {
    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, message, LocalDateTime.now());
    }

    public static <T> ApiResponse<T> fail(String message) {
        return new ApiResponse<>(false, null, message, LocalDateTime.now());
    }
}
