package com.bookmate.backend;

public record UserDto(Long id, String username, String account, String avatarUrl, String bio, String token, String tags, String role) {
    public UserDto(Long id, String username, String account, String avatarUrl, String bio, String token, String tags) {
        this(id, username, account, avatarUrl, bio, token, tags, "user");
    }
    public UserDto(Long id, String username, String account, String avatarUrl, String bio, String token) {
        this(id, username, account, avatarUrl, bio, token, null, "user");
    }
}
