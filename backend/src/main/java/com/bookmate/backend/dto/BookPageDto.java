package com.bookmate.backend.dto;

/**
 * BookPageDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

import java.util.List;

public record BookPageDto(
        List<BookDto> items,
        long total,
        int page,
        int size
) {}
