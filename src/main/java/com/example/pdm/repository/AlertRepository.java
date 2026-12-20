package com.example.pdm.repository;

import com.example.pdm.entity.Alert;
import com.example.pdm.entity.Severity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    Page<Alert> findBySeverity(Severity severity, Pageable pageable);

    Page<Alert> findByAcknowledged(boolean acknowledged, Pageable pageable);

    Page<Alert> findBySeverityAndAcknowledged(Severity severity, boolean acknowledged, Pageable pageable);

    long countBySeverityAndAcknowledgedFalse(Severity severity);

    /** Number of distinct machines that have at least one unacknowledged alert of the given severities. */
    @Query("select count(distinct a.machine.id) from Alert a "
            + "where a.acknowledged = false and a.severity in :severities")
    long countMachinesWithActiveAlerts(@Param("severities") Collection<Severity> severities);
}
