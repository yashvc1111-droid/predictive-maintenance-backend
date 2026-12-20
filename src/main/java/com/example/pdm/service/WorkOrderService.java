package com.example.pdm.service;

import com.example.pdm.dto.PageResponse;
import com.example.pdm.dto.WorkOrderResponse;
import com.example.pdm.entity.*;
import com.example.pdm.exception.BadRequestException;
import com.example.pdm.exception.InvalidStateTransitionException;
import com.example.pdm.exception.ResourceNotFoundException;
import com.example.pdm.repository.UserRepository;
import com.example.pdm.repository.WorkOrderHistoryRepository;
import com.example.pdm.repository.WorkOrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Work-order lifecycle: creation from alerts, assignment, forward-only status changes and history. */
@Service
public class WorkOrderService {

    static final String SYSTEM_USER = "system";

    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderHistoryRepository historyRepository;
    private final UserRepository userRepository;

    public WorkOrderService(WorkOrderRepository workOrderRepository,
                            WorkOrderHistoryRepository historyRepository,
                            UserRepository userRepository) {
        this.workOrderRepository = workOrderRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
    }

    /**
     * Business rule 2: creates an OPEN work order for the alert, unless this machine already has a
     * work order that is not CLOSED. Returns empty when nothing was created.
     */
    @Transactional
    public Optional<WorkOrder> createForAlert(Machine machine, Alert alert) {
        if (workOrderRepository.existsByMachineIdAndStatusNot(machine.getId(), WorkOrderStatus.CLOSED)) {
            return Optional.empty();
        }
        WorkOrder workOrder = new WorkOrder();
        workOrder.setMachine(machine);
        workOrder.setAlert(alert);
        workOrder.setStatus(WorkOrderStatus.OPEN);
        workOrder.setPriority(alert.getSeverity().toPriority());
        WorkOrder saved = workOrderRepository.save(workOrder);
        // oldStatus = null marks the creation entry in the history
        historyRepository.save(new WorkOrderHistory(saved, null, WorkOrderStatus.OPEN, SYSTEM_USER));
        return Optional.of(saved);
    }

    /** ADMIN assigns a technician. This is the OPEN -> ASSIGNED transition. */
    @Transactional
    public WorkOrderResponse assign(Long workOrderId, Long technicianId, String actorUsername) {
        WorkOrder workOrder = find(workOrderId);
        User technician = userRepository.findById(technicianId)
                .orElseThrow(() -> new ResourceNotFoundException("User", technicianId));
        if (technician.getRole() != Role.TECHNICIAN) {
            throw new BadRequestException("User " + technicianId + " is not a TECHNICIAN");
        }
        applyTransition(workOrder, WorkOrderStatus.ASSIGNED, actorUsername);
        workOrder.setAssignedTo(technician);
        return WorkOrderResponse.from(workOrderRepository.save(workOrder));
    }

    /**
     * Moves a work order forward (rule 3) after checking permissions (rule 4):
     * a TECHNICIAN may only update work orders assigned to them, a VIEWER may not update anything.
     */
    @Transactional
    public WorkOrderResponse updateStatus(Long workOrderId, WorkOrderStatus target, String notes,
                                          String actorUsername) {
        WorkOrder workOrder = find(workOrderId);
        User actor = userRepository.findByUsername(actorUsername)
                .orElseThrow(() -> new AccessDeniedException("Unknown user"));
        checkMayUpdate(actor, workOrder);

        // ASSIGNED needs an assignee, and that is only set by the assign endpoint
        if (target == WorkOrderStatus.ASSIGNED && workOrder.getAssignedTo() == null) {
            throw new InvalidStateTransitionException("Use the assign endpoint to move a work order to ASSIGNED");
        }
        applyTransition(workOrder, target, actorUsername);

        if (notes != null && !notes.isBlank()) {
            String existing = workOrder.getNotes();
            workOrder.setNotes(existing == null || existing.isBlank() ? notes : existing + "\n" + notes);
        }
        return WorkOrderResponse.from(workOrderRepository.save(workOrder));
    }

    @Transactional(readOnly = true)
    public PageResponse<WorkOrderResponse> list(WorkOrderStatus status, int page, int size) {
        var pageable = PageResponse.pageable(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<WorkOrder> result = status == null
                ? workOrderRepository.findAll(pageable)
                : workOrderRepository.findByStatus(status, pageable);
        return PageResponse.from(result.map(WorkOrderResponse::from));
    }

    // ---------------------------------------------------------------- helpers

    private void checkMayUpdate(User actor, WorkOrder workOrder) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        boolean isAssignee = actor.getRole() == Role.TECHNICIAN
                && workOrder.getAssignedTo() != null
                && Objects.equals(workOrder.getAssignedTo().getId(), actor.getId());
        if (!isAssignee) {
            throw new AccessDeniedException("Only an ADMIN or the assigned TECHNICIAN can update this work order");
        }
    }

    /** The one place where a status really changes: validates the move, updates the order, writes history. */
    private void applyTransition(WorkOrder workOrder, WorkOrderStatus target, String changedBy) {
        WorkOrderStatus current = workOrder.getStatus();
        if (!current.canTransitionTo(target)) {
            throw new InvalidStateTransitionException(
                    "Cannot change work order status from " + current + " to " + target);
        }
        workOrder.setStatus(target);
        if (target == WorkOrderStatus.CLOSED) {
            workOrder.setClosedAt(Instant.now());
        }
        historyRepository.save(new WorkOrderHistory(workOrder, current, target, changedBy));
    }

    private WorkOrder find(Long id) {
        return workOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Work order", id));
    }
}
