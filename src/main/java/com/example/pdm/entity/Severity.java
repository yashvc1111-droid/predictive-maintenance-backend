package com.example.pdm.entity;

/** Alert severity, from least to most serious. */
public enum Severity {
    LOW, MEDIUM, HIGH, CRITICAL;

    /** Business rule 2: only HIGH and CRITICAL alerts automatically create a work order. */
    public boolean createsWorkOrder() {
        return this == HIGH || this == CRITICAL;
    }

    /** Work-order priority derived from the alert severity that triggered it. */
    public Priority toPriority() {
        return switch (this) {
            case LOW -> Priority.LOW;
            case MEDIUM -> Priority.MEDIUM;
            case HIGH -> Priority.HIGH;
            case CRITICAL -> Priority.URGENT;
        };
    }
}
