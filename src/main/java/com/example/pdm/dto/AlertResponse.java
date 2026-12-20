package com.example.pdm.dto;

import com.example.pdm.entity.Alert;
import com.example.pdm.entity.Severity;

import java.time.Instant;

public record AlertResponse(Long id, Long machineId, String machineName, Severity severity,
                            String message, Instant createdAt, boolean acknowledged) {

    public static AlertResponse from(Alert a) {
        return new AlertResponse(a.getId(), a.getMachine().getId(), a.getMachine().getName(),
                a.getSeverity(), a.getMessage(), a.getCreatedAt(), a.isAcknowledged());
    }
}
