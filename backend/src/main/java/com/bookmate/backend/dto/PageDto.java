package com.bookmate.backend.dto;

/**
 * PageDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

import java.util.List;

public record PageDto<T>(List<T> items, long totalElements, int totalPages, int currentPage) {

    public static <T> PageDto<T> of(List<T> items, long total, int page, int size) {
        return new PageDto<>(items, total, (int) Math.ceil((double) total / size), page);
    }
}
