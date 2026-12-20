package com.example.pdm.service;

import com.example.pdm.dto.DashboardSummary;
import com.example.pdm.entity.Severity;
import com.example.pdm.entity.WorkOrderStatus;
import com.example.pdm.repository.AlertRepository;
import com.example.pdm.repository.MachineRepository;
import com.example.pdm.repository.WorkOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final MachineRepository machineRepository;
    private final AlertRepository alertRepository;
    private final WorkOrderRepository workOrderRepository;

    public DashboardService(MachineRepository machineRepository, AlertRepository alertRepository,
                            WorkOrderRepository workOrderRepository) {
        this.machineRepository = machineRepository;
        this.alertRepository = alertRepository;
        this.workOrderRepository = workOrderRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        Map<Severity, Long> bySeverity = new EnumMap<>(Severity.class);
        for (Severity severity : Severity.values()) {
            bySeverity.put(severity, alertRepository.countBySeverityAndAcknowledgedFalse(severity));
        }
        long atRisk = alertRepository.countMachinesWithActiveAlerts(List.of(Severity.HIGH, Severity.CRITICAL));
        long openWorkOrders = workOrderRepository.countByStatusNot(WorkOrderStatus.CLOSED);
        return new DashboardSummary(machineRepository.count(), atRisk, openWorkOrders, bySeverity);
    }
}
