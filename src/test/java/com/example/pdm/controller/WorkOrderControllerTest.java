package com.example.pdm.controller;

import com.example.pdm.entity.WorkOrderStatus;
import com.example.pdm.exception.InvalidStateTransitionException;
import com.example.pdm.service.WorkOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WorkOrderController.class)
@AutoConfigureMockMvc(addFilters = false)
class WorkOrderControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private WorkOrderService workOrderService;

    // Filters are off, so we set the logged-in user directly on the request
    private final UsernamePasswordAuthenticationToken tech =
            new UsernamePasswordAuthenticationToken("tech1", "n/a");

    @Test
    void invalidTransition_returns409() throws Exception {
        when(workOrderService.updateStatus(eq(1L), eq(WorkOrderStatus.CLOSED), any(), eq("tech1")))
                .thenThrow(new InvalidStateTransitionException("Cannot change work order status from OPEN to CLOSED"));

        mockMvc.perform(patch("/api/work-orders/1/status")
                        .principal(tech)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Cannot change work order status from OPEN to CLOSED"));
    }

    @Test
    void technicianOnSomeoneElsesWorkOrder_returns403() throws Exception {
        when(workOrderService.updateStatus(eq(1L), any(), any(), eq("tech1")))
                .thenThrow(new AccessDeniedException("Only an ADMIN or the assigned TECHNICIAN can update this work order"));

        mockMvc.perform(patch("/api/work-orders/1/status")
                        .principal(tech)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void missingStatus_returns400() throws Exception {
        mockMvc.perform(patch("/api/work-orders/1/status")
                        .principal(tech)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("status"));
    }

    @Test
    void unknownStatusValue_returns400() throws Exception {
        mockMvc.perform(patch("/api/work-orders/1/status")
                        .principal(tech)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FLYING\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void assignWithoutTechnicianId_returns400() throws Exception {
        mockMvc.perform(patch("/api/work-orders/1/assign")
                        .principal(new UsernamePasswordAuthenticationToken("admin", "n/a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
