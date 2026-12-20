package com.example.pdm.exception;

/** Maps to HTTP 409. Thrown when a work-order status change breaks the OPEN -> ... -> CLOSED order. */
public class InvalidStateTransitionException extends RuntimeException {
    public InvalidStateTransitionException(String message) {
        super(message);
    }
}
