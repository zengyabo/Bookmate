package com.bookmate.backend;

import java.time.LocalDateTime;

public record BookmarkNoteDto(
        Long id,
        Long userId,
        Long bookId,
        String bookTitle,
        String content,
        String note,
        Integer page,
        String type,
        LocalDateTime createdAt
) {}
