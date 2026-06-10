package com.bookmate.backend.exception;

/**
 * GlobalExceptionHandler - 系统配置/组件类
 * Spring 配置、过滤器、WebSocket 处理器或应用入口
 */

import com.bookmate.backend.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AuthException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiResponse<Void> handleAuth(AuthException e) {
        String msg = e.getMessage();
        if (msg == null || msg.isBlank()) {
            msg = "请先登录";
        }
        return ApiResponse.fail(msg);
    }

    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleBadRequest(BadRequestException e) {
        String msg = e.getMessage();
        if (msg == null || msg.isBlank()) {
            msg = "参数有误，请检查后重试";
        }
        return ApiResponse.fail(msg);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleIllegalArgument(IllegalArgumentException e) {
        String msg = e.getMessage();
        if (msg == null || msg.isBlank()) {
            msg = "操作失败，请稍后再试";
        }
        return ApiResponse.fail(msg);
    }
}
