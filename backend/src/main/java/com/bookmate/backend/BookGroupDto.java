package com.bookmate.backend;

public record BookGroupDto(
    Long id,
    String name,
    String description,
    String coverUrl,
    int memberCount,
    String currentBook,
    String status
) {}
