package com.example.pdm.exception;

/** Maps to HTTP 502. Thrown when the Python ML service cannot be reached or returns an error. */
public class ExternalServiceException extends RuntimeException {
    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
