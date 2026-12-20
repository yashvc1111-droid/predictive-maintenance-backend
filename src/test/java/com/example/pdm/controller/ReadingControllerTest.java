package com.example.pdm.controller;

import com.example.pdm.dto.ReadingIngestResponse;
import com.example.pdm.dto.ReadingResponse;
import com.example.pdm.service.ReadingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReadingController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReadingControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private ReadingService readingService;

    @Test
    void postReading_returns201() throws Exception {
        ReadingResponse reading = new ReadingResponse(1L, 7L, Instant.now(), 100,
                Map.of("sensor_2", 642.1), 50.0, 0.1);
        when(readingService.ingest(eq(7L), any())).thenReturn(new ReadingIngestResponse(reading, null, null));

        mockMvc.perform(post("/api/machines/7/readings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cycle\":100,\"sensorValues\":{\"sensor_2\":642.1},\"predictedRul\":50.0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reading.machineId").value(7))
                .andExpect(jsonPath("$.alert").doesNotExist());
    }

    @Test
    void negativeRul_returns400() throws Exception {
        mockMvc.perform(post("/api/machines/7/readings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cycle\":100,\"predictedRul\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("predictedRul"));
    }

    @Test
    void failureProbabilityAboveOne_returns400() throws Exception {
        mockMvc.perform(post("/api/machines/7/readings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"predictedRul\":10,\"failureProbability\":1.5}"))
                .andExpect(status().isBadRequest());
    }
}
