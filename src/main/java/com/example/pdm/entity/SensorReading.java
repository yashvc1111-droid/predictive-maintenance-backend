package com.example.pdm.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** One reading from a machine, plus the RUL predicted by the ML model for that moment. */
@Entity
@Table(name = "sensor_readings")
public class SensorReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "machine_id", nullable = false)
    private Machine machine;

    @Column(name = "recorded_at", nullable = false)
    private Instant timestamp;

    /** Operating cycle number (as in NASA C-MAPSS). */
    @Column(name = "cycle_no")
    private Integer cycle;

    /** Sensor name -> value, stored as a PostgreSQL JSONB column so any number of sensors fits. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sensor_values", columnDefinition = "jsonb")
    private Map<String, Double> sensorValues = new HashMap<>();

    @Column(name = "predicted_rul", nullable = false)
    private Double predictedRul;

    @Column(name = "failure_probability")
    private Double failureProbability;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Machine getMachine() { return machine; }
    public void setMachine(Machine machine) { this.machine = machine; }
    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
    public Integer getCycle() { return cycle; }
    public void setCycle(Integer cycle) { this.cycle = cycle; }
    public Map<String, Double> getSensorValues() { return sensorValues; }
    public void setSensorValues(Map<String, Double> sensorValues) { this.sensorValues = sensorValues; }
    public Double getPredictedRul() { return predictedRul; }
    public void setPredictedRul(Double predictedRul) { this.predictedRul = predictedRul; }
    public Double getFailureProbability() { return failureProbability; }
    public void setFailureProbability(Double failureProbability) { this.failureProbability = failureProbability; }
}
