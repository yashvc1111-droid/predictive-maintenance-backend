package com.example.pdm.controller;

import com.example.pdm.dto.AlertResponse;
import com.example.pdm.dto.PageResponse;
import com.example.pdm.entity.Severity;
import com.example.pdm.service.AlertService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public PageResponse<AlertResponse> list(@RequestParam(required = false) Severity severity,
                                            @RequestParam(required = false) Boolean acknowledged,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return alertService.list(severity, acknowledged, page, size);
    }

    @PatchMapping("/{id}/acknowledge")
    @PreAuthorize("hasAnyRole('ADMIN','TECHNICIAN')")
    public AlertResponse acknowledge(@PathVariable Long id) {
        return alertService.acknowledge(id);
    }
}
