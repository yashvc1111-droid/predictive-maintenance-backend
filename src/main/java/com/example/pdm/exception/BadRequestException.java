package com.example.pdm.exception;

/** Maps to HTTP 400 for business-level input problems that Bean Validation cannot express. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
