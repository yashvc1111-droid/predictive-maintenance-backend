package com.example.pdm.service;

import com.example.pdm.config.AlertProperties;
import com.example.pdm.dto.ReadingIngestResponse;
import com.example.pdm.dto.ReadingRequest;
import com.example.pdm.entity.*;
import com.example.pdm.exception.BadRequestException;
import com.example.pdm.exception.ResourceNotFoundException;
import com.example.pdm.repository.AlertRepository;
import com.example.pdm.repository.MachineRepository;
import com.example.pdm.repository.SensorReadingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** The main flow: reading in -> alert rule -> work-order rule. Uses the real AlertRuleEngine. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReadingServiceTest {

    @Mock private MachineRepository machineRepository;
    @Mock private SensorReadingRepository readingRepository;
    @Mock private AlertRepository alertRepository;
    @Mock private WorkOrderService workOrderService;
    @Mock private MlPredictionClient mlClient;

    private ReadingService service;
    private Machine machine;

    @BeforeEach
    void setUp() {
        AlertRuleEngine engine = new AlertRuleEngine(new AlertProperties(30, 10, 20, 25));
        service = new ReadingService(machineRepository, readingRepository, alertRepository,
                workOrderService, engine, mlClient);

        machine = new Machine();
        machine.setId(1L);
        machine.setName("Engine A1");
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));
        when(readingRepository.save(any(SensorReading.class))).thenAnswer(inv -> inv.getArgument(0));
        when(alertRepository.save(any(Alert.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mlClient.isEnabled()).thenReturn(false);
    }

    @Test
    void rulAboveThreshold_createsNoAlertAndNoWorkOrder() {
        ReadingIngestResponse result = service.ingest(1L, request(80.0));

        assertNotNull(result.reading());
        assertNull(result.alert());
        assertNull(result.workOrder());
        verify(alertRepository, never()).save(any(Alert.class));
        verifyNoInteractions(workOrderService);
    }

    @Test
    void mediumAlert_isCreatedButNoWorkOrder() {
        ReadingIngestResponse result = service.ingest(1L, request(22.0));

        assertNotNull(result.alert());
        assertEquals(Severity.MEDIUM, result.alert().severity());
        assertNull(result.workOrder());
        verify(workOrderService, never()).createForAlert(any(Machine.class), any(Alert.class));
    }

    @Test
    void lowAlert_isCreatedButNoWorkOrder() {
        ReadingIngestResponse result = service.ingest(1L, request(28.0));

        assertEquals(Severity.LOW, result.alert().severity());
        assertNull(result.workOrder());
    }

    @Test
    void highAlert_createsWorkOrder() {
        WorkOrder wo = new WorkOrder();
        wo.setId(5L);
        wo.setMachine(machine);
        wo.setStatus(WorkOrderStatus.OPEN);
        wo.setPriority(Priority.HIGH);
        when(workOrderService.createForAlert(eq(machine), any(Alert.class))).thenReturn(Optional.of(wo));

        ReadingIngestResponse result = service.ingest(1L, request(15.0));

        assertEquals(Severity.HIGH, result.alert().severity());
        assertNotNull(result.workOrder());
        assertEquals(5L, result.workOrder().id());
    }

    @Test
    void criticalAlert_whenWorkOrderAlreadyOpen_returnsAlertWithoutNewWorkOrder() {
        // WorkOrderService returns empty when the machine already has a non-closed work order
        when(workOrderService.createForAlert(eq(machine), any(Alert.class))).thenReturn(Optional.empty());

        ReadingIngestResponse result = service.ingest(1L, request(5.0));

        assertEquals(Severity.CRITICAL, result.alert().severity());
        assertNull(result.workOrder());
        verify(workOrderService).createForAlert(eq(machine), any(Alert.class));
    }

    @Test
    void missingRulWithMlDisabled_isRejected() {
        ReadingRequest noRul = new ReadingRequest(null, 10, Map.of("sensor_2", 641.0), null, null);

        assertThrows(BadRequestException.class, () -> service.ingest(1L, noRul));
        verify(readingRepository, never()).save(any(SensorReading.class));
    }

    @Test
    void unknownMachine_throwsNotFound() {
        when(machineRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.ingest(99L, request(10.0)));
    }

    private ReadingRequest request(double rul) {
        return new ReadingRequest(null, 100, Map.of("sensor_2", 642.1), rul, 0.4);
    }
}
