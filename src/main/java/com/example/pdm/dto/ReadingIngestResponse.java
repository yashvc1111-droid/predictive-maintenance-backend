package com.example.pdm.dto;

/** Result of posting a reading: the saved reading, plus the alert / work order it triggered (or null). */
public record ReadingIngestResponse(ReadingResponse reading, AlertResponse alert, WorkOrderResponse workOrder) {
}
