package br.com.jose.persistence.repositories.memory;

import br.com.jose.persistence.repositories.ComputerRepository;
import br.com.jose.shared.model.Computer;
import br.com.jose.shared.enums.ComputerStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryComputerRepository implements ComputerRepository {

    private final Map<UUID, Computer> storage = new HashMap<>();
    private final Map<UUID, UUID> laboratoryIds = new HashMap<>();

    @Override
    public Computer save(Computer computer, UUID laboratoryId) {
        storage.put(computer.getId(), computer);
        laboratoryIds.put(computer.getId(), laboratoryId);
        return computer;
    }

    @Override
    public void updateStatus(UUID computerId, ComputerStatus status) {
        Computer computer = storage.get(computerId);
        if (computer != null) {
            computer.changeStatus(status);
        }
    }

    @Override
    public Optional<Computer> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Computer> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public List<Computer> findByLaboratoryId(UUID laboratoryId) {
        return storage.values().stream()
                .filter(computer -> laboratoryId.equals(laboratoryIds.get(computer.getId())))
                .toList();
    }
}
