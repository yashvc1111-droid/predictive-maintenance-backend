package com.example.pdm.entity;

/**
 * Work-order lifecycle. Business rule 3: status only moves forward, one step at a time:
 * OPEN -> ASSIGNED -> IN_PROGRESS -> CLOSED. Keeping the rule inside the enum makes it easy to unit test.
 */
public enum WorkOrderStatus {
    OPEN, ASSIGNED, IN_PROGRESS, CLOSED;

    public boolean canTransitionTo(WorkOrderStatus target) {
        return switch (this) {
            case OPEN -> target == ASSIGNED;
            case ASSIGNED -> target == IN_PROGRESS;
            case IN_PROGRESS -> target == CLOSED;
            case CLOSED -> false; // terminal state
        };
    }
}
