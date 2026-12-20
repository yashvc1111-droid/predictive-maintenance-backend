package com.example.pdm.exception;

/** Maps to HTTP 409 (for example, a username that is already taken). */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
