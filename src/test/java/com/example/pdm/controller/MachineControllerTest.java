package com.example.pdm.controller;

import com.example.pdm.dto.MachineResponse;
import com.example.pdm.entity.MachineStatus;
import com.example.pdm.exception.ResourceNotFoundException;
import com.example.pdm.service.MachineService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests the web layer only (JSON, validation, status codes, error format).
 * Security filters are switched off here; role rules are enforced by @PreAuthorize and are NOT covered by these tests.
 */
@WebMvcTest(MachineController.class)
@AutoConfigureMockMvc(addFilters = false)
class MachineControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private MachineService machineService;

    @Test
    void createMachine_returns201WithBody() throws Exception {
        when(machineService.create(any())).thenReturn(
                new MachineResponse(1L, "Engine A1", "Turbofan", "Cell 1", MachineStatus.OPERATIONAL, Instant.now()));

        mockMvc.perform(post("/api/machines")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Engine A1\",\"type\":\"Turbofan\",\"location\":\"Cell 1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Engine A1"))
                .andExpect(jsonPath("$.status").value("OPERATIONAL"));
    }

    @Test
    void createMachine_withBlankName_returns400WithFieldDetails() throws Exception {
        mockMvc.perform(post("/api/machines")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"type\":\"Turbofan\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details[0].field").value("name"));
    }

    @Test
    void getMachine_whenMissing_returns404InStandardErrorFormat() throws Exception {
        when(machineService.get(eq(42L))).thenThrow(new ResourceNotFoundException("Machine", 42L));

        mockMvc.perform(get("/api/machines/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/machines/42"));
    }

    @Test
    void invalidJson_returns400() throws Exception {
        mockMvc.perform(post("/api/machines")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest());
    }
}
