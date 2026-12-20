package com.example.pdm.service;

import com.example.pdm.entity.*;
import com.example.pdm.exception.BadRequestException;
import com.example.pdm.exception.InvalidStateTransitionException;
import com.example.pdm.repository.UserRepository;
import com.example.pdm.repository.WorkOrderHistoryRepository;
import com.example.pdm.repository.WorkOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Rules 2, 3 and 4 for work orders, using mocked repositories (no database). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WorkOrderServiceTest {

    @Mock private WorkOrderRepository workOrderRepository;
    @Mock private WorkOrderHistoryRepository historyRepository;
    @Mock private UserRepository userRepository;

    private WorkOrderService service;
    private Machine machine;
    private User admin;
    private User tech1;
    private User tech2;

    @BeforeEach
    void setUp() {
        service = new WorkOrderService(workOrderRepository, historyRepository, userRepository);

        machine = new Machine();
        machine.setId(1L);
        machine.setName("Engine A1");

        admin = user(1L, "admin", Role.ADMIN);
        tech1 = user(2L, "tech1", Role.TECHNICIAN);
        tech2 = user(3L, "tech2", Role.TECHNICIAN);

        // save() returns whatever it was given, like a real repository would
        when(workOrderRepository.save(any(WorkOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(userRepository.findByUsername("tech1")).thenReturn(Optional.of(tech1));
        when(userRepository.findByUsername("tech2")).thenReturn(Optional.of(tech2));
    }

    // ---------------------------------------------------------------- creation (rule 2)

    @Test
    void createForAlert_createsOpenWorkOrderAndHistoryEntry() {
        when(workOrderRepository.existsByMachineIdAndStatusNot(1L, WorkOrderStatus.CLOSED)).thenReturn(false);
        Alert alert = new Alert(machine, Severity.CRITICAL, "msg");

        Optional<WorkOrder> created = service.createForAlert(machine, alert);

        assertTrue(created.isPresent());
        assertEquals(WorkOrderStatus.OPEN, created.get().getStatus());
        assertEquals(Priority.URGENT, created.get().getPriority());

        ArgumentCaptor<WorkOrderHistory> captor = ArgumentCaptor.forClass(WorkOrderHistory.class);
        verify(historyRepository).save(captor.capture());
        assertNull(captor.getValue().getOldStatus());
        assertEquals(WorkOrderStatus.OPEN, captor.getValue().getNewStatus());
        assertEquals("system", captor.getValue().getChangedBy());
    }

    @Test
    void createForAlert_doesNothingWhenMachineAlreadyHasOpenWorkOrder() {
        when(workOrderRepository.existsByMachineIdAndStatusNot(1L, WorkOrderStatus.CLOSED)).thenReturn(true);

        Optional<WorkOrder> created = service.createForAlert(machine, new Alert(machine, Severity.HIGH, "msg"));

        assertTrue(created.isEmpty());
        verify(workOrderRepository, never()).save(any(WorkOrder.class));
        verify(historyRepository, never()).save(any(WorkOrderHistory.class));
    }

    // ---------------------------------------------------------------- assign

    @Test
    void assign_movesOpenToAssignedAndRecordsHistory() {
        WorkOrder wo = workOrder(10L, WorkOrderStatus.OPEN, null);
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));
        when(userRepository.findById(2L)).thenReturn(Optional.of(tech1));

        service.assign(10L, 2L, "admin");

        assertEquals(WorkOrderStatus.ASSIGNED, wo.getStatus());
        assertSame(tech1, wo.getAssignedTo());
        ArgumentCaptor<WorkOrderHistory> captor = ArgumentCaptor.forClass(WorkOrderHistory.class);
        verify(historyRepository).save(captor.capture());
        assertEquals(WorkOrderStatus.OPEN, captor.getValue().getOldStatus());
        assertEquals(WorkOrderStatus.ASSIGNED, captor.getValue().getNewStatus());
        assertEquals("admin", captor.getValue().getChangedBy());
    }

    @Test
    void assign_rejectsUserWhoIsNotATechnician() {
        WorkOrder wo = workOrder(10L, WorkOrderStatus.OPEN, null);
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(BadRequestException.class, () -> service.assign(10L, 1L, "admin"));
        verify(historyRepository, never()).save(any(WorkOrderHistory.class));
    }

    @Test
    void assign_failsWhenWorkOrderIsNotOpen() {
        WorkOrder wo = workOrder(10L, WorkOrderStatus.IN_PROGRESS, tech1);
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));
        when(userRepository.findById(3L)).thenReturn(Optional.of(tech2));

        assertThrows(InvalidStateTransitionException.class, () -> service.assign(10L, 3L, "admin"));
    }

    // ---------------------------------------------------------------- status changes (rules 3 and 4)

    @Test
    void assignedTechnicianCanMoveToInProgress() {
        WorkOrder wo = workOrder(10L, WorkOrderStatus.ASSIGNED, tech1);
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));

        service.updateStatus(10L, WorkOrderStatus.IN_PROGRESS, null, "tech1");

        assertEquals(WorkOrderStatus.IN_PROGRESS, wo.getStatus());
        ArgumentCaptor<WorkOrderHistory> captor = ArgumentCaptor.forClass(WorkOrderHistory.class);
        verify(historyRepository).save(captor.capture());
        assertEquals(WorkOrderStatus.ASSIGNED, captor.getValue().getOldStatus());
        assertEquals(WorkOrderStatus.IN_PROGRESS, captor.getValue().getNewStatus());
        assertEquals("tech1", captor.getValue().getChangedBy());
    }

    @Test
    void closingSetsClosedAtAndAppendsNotes() {
        WorkOrder wo = workOrder(10L, WorkOrderStatus.IN_PROGRESS, tech1);
        wo.setNotes("Bearing inspected");
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));

        service.updateStatus(10L, WorkOrderStatus.CLOSED, "Replaced bearing", "tech1");

        assertEquals(WorkOrderStatus.CLOSED, wo.getStatus());
        assertNotNull(wo.getClosedAt());
        assertEquals("Bearing inspected\nReplaced bearing", wo.getNotes());
    }

    @Test
    void skippingAStepIsRejectedAndNothingIsSaved() {
        WorkOrder wo = workOrder(10L, WorkOrderStatus.OPEN, null);
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));

        assertThrows(InvalidStateTransitionException.class,
                () -> service.updateStatus(10L, WorkOrderStatus.CLOSED, null, "admin"));

        assertEquals(WorkOrderStatus.OPEN, wo.getStatus());
        verify(historyRepository, never()).save(any(WorkOrderHistory.class));
    }

    @Test
    void goingBackwardsIsRejected() {
        WorkOrder wo = workOrder(10L, WorkOrderStatus.IN_PROGRESS, tech1);
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));

        assertThrows(InvalidStateTransitionException.class,
                () -> service.updateStatus(10L, WorkOrderStatus.ASSIGNED, null, "admin"));
    }

    @Test
    void closedWorkOrderCannotChangeAgain() {
        WorkOrder wo = workOrder(10L, WorkOrderStatus.CLOSED, tech1);
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));

        assertThrows(InvalidStateTransitionException.class,
                () -> service.updateStatus(10L, WorkOrderStatus.IN_PROGRESS, null, "admin"));
    }

    @Test
    void movingToAssignedWithoutAssigneeMustUseAssignEndpoint() {
        WorkOrder wo = workOrder(10L, WorkOrderStatus.OPEN, null);
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));

        assertThrows(InvalidStateTransitionException.class,
                () -> service.updateStatus(10L, WorkOrderStatus.ASSIGNED, null, "admin"));
    }

    @Test
    void technicianCannotUpdateWorkOrderAssignedToSomeoneElse() {
        WorkOrder wo = workOrder(10L, WorkOrderStatus.ASSIGNED, tech1);
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));

        assertThrows(AccessDeniedException.class,
                () -> service.updateStatus(10L, WorkOrderStatus.IN_PROGRESS, null, "tech2"));
        assertEquals(WorkOrderStatus.ASSIGNED, wo.getStatus());
    }

    @Test
    void viewerCannotUpdateWorkOrders() {
        User viewer = user(4L, "viewer", Role.VIEWER);
        when(userRepository.findByUsername("viewer")).thenReturn(Optional.of(viewer));
        WorkOrder wo = workOrder(10L, WorkOrderStatus.ASSIGNED, tech1);
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));

        assertThrows(AccessDeniedException.class,
                () -> service.updateStatus(10L, WorkOrderStatus.IN_PROGRESS, null, "viewer"));
    }

    @Test
    void adminCanUpdateAnyWorkOrder() {
        WorkOrder wo = workOrder(10L, WorkOrderStatus.ASSIGNED, tech1);
        when(workOrderRepository.findById(10L)).thenReturn(Optional.of(wo));

        service.updateStatus(10L, WorkOrderStatus.IN_PROGRESS, null, "admin");

        assertEquals(WorkOrderStatus.IN_PROGRESS, wo.getStatus());
    }

    // ---------------------------------------------------------------- helpers

    private User user(Long id, String username, Role role) {
        User u = new User(username, "hash", role);
        u.setId(id);
        return u;
    }

    private WorkOrder workOrder(Long id, WorkOrderStatus status, User assignee) {
        WorkOrder wo = new WorkOrder();
        wo.setId(id);
        wo.setMachine(machine);
        wo.setStatus(status);
        wo.setPriority(Priority.HIGH);
        wo.setAssignedTo(assignee);
        return wo;
    }
}
