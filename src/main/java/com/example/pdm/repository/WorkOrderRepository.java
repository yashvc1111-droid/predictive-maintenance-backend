package com.example.pdm.repository;

import com.example.pdm.entity.WorkOrder;
import com.example.pdm.entity.WorkOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {

    Page<WorkOrder> findByStatus(WorkOrderStatus status, Pageable pageable);

    /** Used for business rule 2: "is there already a work order for this machine that is not CLOSED?" */
    boolean existsByMachineIdAndStatusNot(Long machineId, WorkOrderStatus status);

    long countByStatusNot(WorkOrderStatus status);
}
