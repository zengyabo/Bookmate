package com.bookmate.backend;

import java.util.List;

public record BookPageDto(
        List<BookDto> items,
        long total,
        int page,
        int size
) {}
