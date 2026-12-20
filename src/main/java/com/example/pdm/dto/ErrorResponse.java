package com.example.pdm.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/** The single error format returned by the whole API. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldIssue> details) {

    /** One validation problem, e.g. field "name" -> "must not be blank". */
    public record FieldIssue(String field, String message) {
    }
}
