package com.example.pdm.dto;

import com.example.pdm.entity.WorkOrderStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StatusUpdateRequest(@NotNull WorkOrderStatus status, @Size(max = 1000) String notes) {
}
