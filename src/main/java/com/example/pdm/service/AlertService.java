package com.example.pdm.service;

import com.example.pdm.dto.AlertResponse;
import com.example.pdm.dto.PageResponse;
import com.example.pdm.entity.Alert;
import com.example.pdm.entity.Severity;
import com.example.pdm.exception.ResourceNotFoundException;
import com.example.pdm.repository.AlertRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertService {

    private final AlertRepository alertRepository;

    public AlertService(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    /** Optional filters: severity and/or acknowledged. Newest alerts first. */
    @Transactional(readOnly = true)
    public PageResponse<AlertResponse> list(Severity severity, Boolean acknowledged, int page, int size) {
        Pageable pageable = PageResponse.pageable(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Alert> result;
        if (severity != null && acknowledged != null) {
            result = alertRepository.findBySeverityAndAcknowledged(severity, acknowledged, pageable);
        } else if (severity != null) {
            result = alertRepository.findBySeverity(severity, pageable);
        } else if (acknowledged != null) {
            result = alertRepository.findByAcknowledged(acknowledged, pageable);
        } else {
            result = alertRepository.findAll(pageable);
        }
        return PageResponse.from(result.map(AlertResponse::from));
    }

    /** Acknowledging twice is harmless (idempotent). */
    @Transactional
    public AlertResponse acknowledge(Long id) {
        Alert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert", id));
        alert.setAcknowledged(true);
        return AlertResponse.from(alertRepository.save(alert));
    }
}
