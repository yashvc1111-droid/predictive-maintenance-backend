package com.example.pdm.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Audit trail: one row for every status change of a work order (oldStatus is null on creation). */
@Entity
@Table(name = "work_order_history")
public class WorkOrderHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_status", length = 20)
    private WorkOrderStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    private WorkOrderStatus newStatus;

    /** Username of the person who made the change, or "system" for automatic creation. */
    @Column(name = "changed_by", nullable = false, length = 50)
    private String changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    public WorkOrderHistory() {
    }

    public WorkOrderHistory(WorkOrder workOrder, WorkOrderStatus oldStatus, WorkOrderStatus newStatus, String changedBy) {
        this.workOrder = workOrder;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.changedBy = changedBy;
        this.changedAt = Instant.now();
    }

    public Long getId() { return id; }
    public WorkOrder getWorkOrder() { return workOrder; }
    public WorkOrderStatus getOldStatus() { return oldStatus; }
    public WorkOrderStatus getNewStatus() { return newStatus; }
    public String getChangedBy() { return changedBy; }
    public Instant getChangedAt() { return changedAt; }
}
