package com.bookmate.backend.dto;

/**
 * CreateBookGroupRequest - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

public record CreateBookGroupRequest(String name, String description, String coverUrl, String currentBook, Long creatorId) {}
