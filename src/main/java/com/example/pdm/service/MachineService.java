package com.example.pdm.service;

import com.example.pdm.dto.MachineRequest;
import com.example.pdm.dto.MachineResponse;
import com.example.pdm.dto.PageResponse;
import com.example.pdm.entity.Machine;
import com.example.pdm.entity.MachineStatus;
import com.example.pdm.exception.ResourceNotFoundException;
import com.example.pdm.repository.MachineRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MachineService {

    private final MachineRepository machineRepository;

    public MachineService(MachineRepository machineRepository) {
        this.machineRepository = machineRepository;
    }

    @Transactional
    public MachineResponse create(MachineRequest request) {
        Machine machine = new Machine();
        apply(machine, request);
        return MachineResponse.from(machineRepository.save(machine));
    }

    @Transactional(readOnly = true)
    public MachineResponse get(Long id) {
        return MachineResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<MachineResponse> list(int page, int size) {
        return PageResponse.from(machineRepository
                .findAll(PageResponse.pageable(page, size, Sort.by("id")))
                .map(MachineResponse::from));
    }

    @Transactional
    public MachineResponse update(Long id, MachineRequest request) {
        Machine machine = find(id);
        apply(machine, request);
        return MachineResponse.from(machineRepository.save(machine));
    }

    /**
     * Deleting a machine that already has readings, alerts or work orders breaks a foreign key.
     * flush() forces the SQL now so the resulting DataIntegrityViolationException is mapped to HTTP 409
     * by the global exception handler (history is never silently deleted).
     */
    @Transactional
    public void delete(Long id) {
        Machine machine = find(id);
        machineRepository.delete(machine);
        machineRepository.flush();
    }

    private Machine find(Long id) {
        return machineRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Machine", id));
    }

    private void apply(Machine machine, MachineRequest request) {
        machine.setName(request.name());
        machine.setType(request.type());
        machine.setLocation(request.location());
        machine.setStatus(request.status() == null ? MachineStatus.OPERATIONAL : request.status());
    }
}
