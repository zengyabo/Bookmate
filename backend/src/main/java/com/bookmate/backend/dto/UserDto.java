package com.bookmate.backend.dto;

/**
 * UserDto - 数据传输对象
 * 用于 API 请求/响应数据的序列化和反序列化
 */

public record UserDto(Long id, String username, String account, String avatarUrl, String bio, String token, String tags, String role) {
    public UserDto(Long id, String username, String account, String avatarUrl, String bio, String token, String tags) {
        this(id, username, account, avatarUrl, bio, token, tags, "user");
    }
    public UserDto(Long id, String username, String account, String avatarUrl, String bio, String token) {
        this(id, username, account, avatarUrl, bio, token, null, "user");
    }
}
