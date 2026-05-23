package com.bookmate.backend;

public record ChangePasswordRequest(String account, String oldPassword, String newPassword) {}
