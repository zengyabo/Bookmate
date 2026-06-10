package com.bookmate.backend.dto;

/**
 * ChangePasswordRequest - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

public record ChangePasswordRequest(String account, String oldPassword, String newPassword) {}
