package com.bookmate.backend.exception;

/**
 * AuthException - 自定义异常类
 * 业务异常定义，配合 GlobalExceptionHandler 统一处理
 */

/**
 * Thrown when a user is not authenticated or not authorized.
 * Mapped to HTTP 401 by GlobalExceptionHandler.
 */
public class AuthException extends RuntimeException {
    public AuthException(String message) {
        super(message);
    }
}
