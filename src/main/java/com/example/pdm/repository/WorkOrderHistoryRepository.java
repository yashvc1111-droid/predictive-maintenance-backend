package com.example.pdm.repository;

import com.example.pdm.entity.WorkOrderHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderHistoryRepository extends JpaRepository<WorkOrderHistory, Long> {
}
