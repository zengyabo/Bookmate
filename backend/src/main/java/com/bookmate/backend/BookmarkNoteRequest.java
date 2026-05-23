package com.bookmate.backend;

public record BookmarkNoteRequest(
        Long userId,
        Long bookId,
        String bookTitle,
        String content,
        String note,
        Integer page,
        String type
) {}
