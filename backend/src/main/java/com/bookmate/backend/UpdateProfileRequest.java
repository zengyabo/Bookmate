package com.bookmate.backend;

public record UpdateProfileRequest(
        String username,
        String avatarUrl,
        String bio,
        String tags
) {}
