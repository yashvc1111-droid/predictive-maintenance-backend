package com.example.pdm.dto;

import com.example.pdm.entity.Machine;
import com.example.pdm.entity.MachineStatus;

import java.time.Instant;

public record MachineResponse(Long id, String name, String type, String location,
                              MachineStatus status, Instant createdAt) {

    public static MachineResponse from(Machine m) {
        return new MachineResponse(m.getId(), m.getName(), m.getType(), m.getLocation(),
                m.getStatus(), m.getCreatedAt());
    }
}
