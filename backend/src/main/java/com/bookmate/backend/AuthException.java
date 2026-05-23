package com.bookmate.backend;

/**
 * Thrown when a user is not authenticated or not authorized.
 * Mapped to HTTP 401 by GlobalExceptionHandler.
 */
public class AuthException extends RuntimeException {
    public AuthException(String message) {
        super(message);
    }
}
