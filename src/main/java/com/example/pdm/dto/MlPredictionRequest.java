package com.example.pdm.dto;

import java.util.Map;

/** JSON body sent to the Python ML service POST /predict. */
public record MlPredictionRequest(Long machineId, Integer cycle, Map<String, Double> sensorValues) {
}
