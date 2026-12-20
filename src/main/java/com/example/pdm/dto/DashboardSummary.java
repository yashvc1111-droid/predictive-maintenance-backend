package com.example.pdm.dto;

import com.example.pdm.entity.Severity;

import java.util.Map;

/**
 * totalMachines            - all machines
 * machinesAtRisk           - machines with at least one unacknowledged HIGH or CRITICAL alert
 * openWorkOrders           - work orders that are not CLOSED
 * activeAlertsBySeverity   - unacknowledged alerts per severity (every severity is present, even with 0)
 */
public record DashboardSummary(long totalMachines, long machinesAtRisk, long openWorkOrders,
                               Map<Severity, Long> activeAlertsBySeverity) {
}
