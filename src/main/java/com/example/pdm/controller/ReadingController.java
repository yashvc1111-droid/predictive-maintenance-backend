package com.example.pdm.controller;

import com.example.pdm.dto.PageResponse;
import com.example.pdm.dto.ReadingIngestResponse;
import com.example.pdm.dto.ReadingRequest;
import com.example.pdm.dto.ReadingResponse;
import com.example.pdm.service.ReadingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Posting readings is ADMIN only (the ML pipeline would use an admin/service account). */
@RestController
@RequestMapping("/api/machines/{machineId}/readings")
public class ReadingController {

    private final ReadingService readingService;

    public ReadingController(ReadingService readingService) {
        this.readingService = readingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ReadingIngestResponse create(@PathVariable Long machineId, @Valid @RequestBody ReadingRequest request) {
        return readingService.ingest(machineId, request);
    }

    @GetMapping
    public PageResponse<ReadingResponse> list(@PathVariable Long machineId,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return readingService.list(machineId, page, size);
    }
}
