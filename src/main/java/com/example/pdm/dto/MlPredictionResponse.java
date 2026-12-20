package com.example.pdm.dto;

/** JSON returned by the Python ML service. failureProbability may be null if the model has none. */
public record MlPredictionResponse(Double predictedRul, Double failureProbability, String model) {
}
