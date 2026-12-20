package com.example.pdm.service;

import com.example.pdm.dto.*;
import com.example.pdm.entity.Alert;
import com.example.pdm.entity.Machine;
import com.example.pdm.entity.SensorReading;
import com.example.pdm.entity.Severity;
import com.example.pdm.entity.WorkOrder;
import com.example.pdm.exception.BadRequestException;
import com.example.pdm.exception.ResourceNotFoundException;
import com.example.pdm.repository.AlertRepository;
import com.example.pdm.repository.MachineRepository;
import com.example.pdm.repository.SensorReadingRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Optional;

/** Main flow: store a reading, then apply the alert and work-order rules to its predicted RUL. */
@Service
public class ReadingService {

    private final MachineRepository machineRepository;
    private final SensorReadingRepository readingRepository;
    private final AlertRepository alertRepository;
    private final WorkOrderService workOrderService;
    private final AlertRuleEngine ruleEngine;
    private final MlPredictionClient mlClient;

    public ReadingService(MachineRepository machineRepository, SensorReadingRepository readingRepository,
                          AlertRepository alertRepository, WorkOrderService workOrderService,
                          AlertRuleEngine ruleEngine, MlPredictionClient mlClient) {
        this.machineRepository = machineRepository;
        this.readingRepository = readingRepository;
        this.alertRepository = alertRepository;
        this.workOrderService = workOrderService;
        this.ruleEngine = ruleEngine;
        this.mlClient = mlClient;
    }

    /**
     * Everything below runs in ONE transaction: if saving the work order fails, the reading and alert
     * are rolled back too, so the data never ends up half-written.
     */
    @Transactional
    public ReadingIngestResponse ingest(Long machineId, ReadingRequest request) {
        Machine machine = machineRepository.findById(machineId)
                .orElseThrow(() -> new ResourceNotFoundException("Machine", machineId));

        Double rul = request.predictedRul();
        Double probability = request.failureProbability();
        if (rul == null) {
            // Phase 2: ask the Python model. Without it the client has to send the prediction itself.
            if (!mlClient.isEnabled()) {
                throw new BadRequestException("predictedRul is required (ML service integration is disabled)");
            }
            MlPredictionResponse prediction = mlClient.predict(machineId, request.cycle(), request.sensorValues());
            rul = prediction.predictedRul();
            if (probability == null) {
                probability = prediction.failureProbability();
            }
        }

        SensorReading reading = new SensorReading();
        reading.setMachine(machine);
        reading.setTimestamp(request.timestamp() == null ? Instant.now() : request.timestamp());
        reading.setCycle(request.cycle());
        reading.setSensorValues(request.sensorValues() == null ? new HashMap<>() : request.sensorValues());
        reading.setPredictedRul(rul);
        reading.setFailureProbability(probability);
        SensorReading savedReading = readingRepository.save(reading);

        Alert alert = null;
        WorkOrder workOrder = null;

        Optional<Severity> severity = ruleEngine.evaluate(rul);          // rule 1
        if (severity.isPresent()) {
            alert = alertRepository.save(new Alert(machine, severity.get(), buildMessage(rul, severity.get())));
            if (severity.get().createsWorkOrder()) {                      // rule 2 (dedupe is in WorkOrderService)
                workOrder = workOrderService.createForAlert(machine, alert).orElse(null);
            }
        }

        return new ReadingIngestResponse(
                ReadingResponse.from(savedReading),
                alert == null ? null : AlertResponse.from(alert),
                workOrder == null ? null : WorkOrderResponse.from(workOrder));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReadingResponse> list(Long machineId, int page, int size) {
        if (!machineRepository.existsById(machineId)) {
            throw new ResourceNotFoundException("Machine", machineId);
        }
        // Newest readings first
        var pageable = PageResponse.pageable(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        return PageResponse.from(readingRepository.findByMachineId(machineId, pageable)
                .map(ReadingResponse::from));
    }

    private String buildMessage(double rul, Severity severity) {
        return String.format(Locale.ROOT, "Predicted RUL %.1f cycles is below threshold %.0f (severity %s)",
                rul, ruleEngine.getThreshold(), severity);
    }
}
