package com.example.pdm.dto;

import com.example.pdm.entity.Priority;
import com.example.pdm.entity.WorkOrder;
import com.example.pdm.entity.WorkOrderStatus;

import java.time.Instant;

public record WorkOrderResponse(Long id, Long machineId, String machineName, Long alertId,
                                Long assignedToId, String assignedToUsername,
                                WorkOrderStatus status, Priority priority, String notes,
                                Instant createdAt, Instant closedAt) {

    public static WorkOrderResponse from(WorkOrder w) {
        return new WorkOrderResponse(
                w.getId(),
                w.getMachine().getId(),
                w.getMachine().getName(),
                w.getAlert() == null ? null : w.getAlert().getId(),
                w.getAssignedTo() == null ? null : w.getAssignedTo().getId(),
                w.getAssignedTo() == null ? null : w.getAssignedTo().getUsername(),
                w.getStatus(), w.getPriority(), w.getNotes(), w.getCreatedAt(), w.getClosedAt());
    }
}
