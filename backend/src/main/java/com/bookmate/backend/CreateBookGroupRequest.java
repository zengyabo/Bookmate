package com.bookmate.backend;

public record CreateBookGroupRequest(String name, String description, String coverUrl, String currentBook, Long creatorId) {}
