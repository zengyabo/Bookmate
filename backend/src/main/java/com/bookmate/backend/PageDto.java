package com.bookmate.backend;

import java.util.List;

public record PageDto<T>(List<T> items, long totalElements, int totalPages, int currentPage) {

    public static <T> PageDto<T> of(List<T> items, long total, int page, int size) {
        return new PageDto<>(items, total, (int) Math.ceil((double) total / size), page);
    }
}
