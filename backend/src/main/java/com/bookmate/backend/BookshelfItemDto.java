package com.bookmate.backend;

public record BookshelfItemDto(Long userId, Long bookId, String title, String coverUrl, int progress, int currentPage, String status) {}
