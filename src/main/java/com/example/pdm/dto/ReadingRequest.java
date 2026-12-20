package com.example.pdm.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.Instant;
import java.util.Map;

/**
 * predictedRul is optional only when the ML-service integration is enabled
 * (the service then asks the Python model for it). Otherwise the service rejects the request with 400.
 */
public record ReadingRequest(
        Instant timestamp,
        @Min(0) Integer cycle,
        Map<String, Double> sensorValues,
        @PositiveOrZero Double predictedRul,
        @DecimalMin("0.0") @DecimalMax("1.0") Double failureProbability) {
}
