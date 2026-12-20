package com.example.pdm.dto;

import com.example.pdm.entity.MachineStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MachineRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 50) String type,
        @Size(max = 100) String location,
        MachineStatus status) {
}
