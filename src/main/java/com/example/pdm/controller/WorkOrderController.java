package com.example.pdm.controller;

import com.example.pdm.dto.AssignRequest;
import com.example.pdm.dto.PageResponse;
import com.example.pdm.dto.StatusUpdateRequest;
import com.example.pdm.dto.WorkOrderResponse;
import com.example.pdm.entity.WorkOrderStatus;
import com.example.pdm.service.WorkOrderService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    public WorkOrderController(WorkOrderService workOrderService) {
        this.workOrderService = workOrderService;
    }

    @GetMapping
    public PageResponse<WorkOrderResponse> list(@RequestParam(required = false) WorkOrderStatus status,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return workOrderService.list(status, page, size);
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkOrderResponse assign(@PathVariable Long id, @Valid @RequestBody AssignRequest request,
                                    Authentication authentication) {
        return workOrderService.assign(id, request.technicianId(), authentication.getName());
    }

    /** ADMIN or TECHNICIAN here; the service additionally checks that a technician owns the work order. */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','TECHNICIAN')")
    public WorkOrderResponse updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request,
                                          Authentication authentication) {
        return workOrderService.updateStatus(id, request.status(), request.notes(), authentication.getName());
    }
}
