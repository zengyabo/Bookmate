package com.bookmate.backend;

public record FavoriteItemDto(Long id, String title, String note, String type, Long sourceId) {
    public FavoriteItemDto(Long id, String title, String note) {
        this(id, title, note, "favorite", null);
    }
}
