package com.bookmate.backend.exception;

/**
 * BadRequestException - 自定义异常类
 * 业务异常定义，配合 GlobalExceptionHandler 统一处理
 */

/**
 * Thrown when request parameters fail validation.
 * Mapped to HTTP 400 by GlobalExceptionHandler.
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
