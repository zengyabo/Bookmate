package com.bookmate.backend.dto;

/**
 * FavoriteItemDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

public record FavoriteItemDto(Long id, String title, String note, String type, Long sourceId) {
    public FavoriteItemDto(Long id, String title, String note) {
        this(id, title, note, "favorite", null);
    }
}
