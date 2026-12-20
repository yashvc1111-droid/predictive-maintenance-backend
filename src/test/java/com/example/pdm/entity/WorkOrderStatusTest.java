package com.example.pdm.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Business rule 3: only OPEN -> ASSIGNED -> IN_PROGRESS -> CLOSED, one step forward at a time. */
class WorkOrderStatusTest {

    @ParameterizedTest
    @CsvSource({"OPEN, ASSIGNED", "ASSIGNED, IN_PROGRESS", "IN_PROGRESS, CLOSED"})
    void allowsOneStepForward(WorkOrderStatus from, WorkOrderStatus to) {
        assertTrue(from.canTransitionTo(to));
    }

    @ParameterizedTest
    @CsvSource({
            "OPEN, IN_PROGRESS",     // skipping a step
            "OPEN, CLOSED",          // skipping steps
            "ASSIGNED, CLOSED",      // skipping a step
            "ASSIGNED, OPEN",        // going backwards
            "IN_PROGRESS, ASSIGNED", // going backwards
            "CLOSED, IN_PROGRESS",   // closed is final
            "OPEN, OPEN"             // no-op is not a transition
    })
    void rejectsEverythingElse(WorkOrderStatus from, WorkOrderStatus to) {
        assertFalse(from.canTransitionTo(to));
    }

    @Test
    void closedHasNoNextStatus() {
        for (WorkOrderStatus target : WorkOrderStatus.values()) {
            assertFalse(WorkOrderStatus.CLOSED.canTransitionTo(target));
        }
    }
}
