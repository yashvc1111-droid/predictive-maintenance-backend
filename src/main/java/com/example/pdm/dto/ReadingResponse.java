package com.example.pdm.dto;

import com.example.pdm.entity.SensorReading;

import java.time.Instant;
import java.util.Map;

public record ReadingResponse(Long id, Long machineId, Instant timestamp, Integer cycle,
                              Map<String, Double> sensorValues, Double predictedRul,
                              Double failureProbability) {

    public static ReadingResponse from(SensorReading r) {
        return new ReadingResponse(r.getId(), r.getMachine().getId(), r.getTimestamp(), r.getCycle(),
                r.getSensorValues(), r.getPredictedRul(), r.getFailureProbability());
    }
}
