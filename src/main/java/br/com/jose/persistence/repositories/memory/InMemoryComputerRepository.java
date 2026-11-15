package br.com.jose.persistence.repositories.memory;

import br.com.jose.persistence.repositories.ComputerRepository;
import br.com.jose.shared.model.Computer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryComputerRepository implements ComputerRepository {

    private final Map<UUID, Computer> storage = new HashMap<>();

    @Override
    public Computer save(Computer computer) {
        storage.put(computer.getId(), computer);
        return computer;
    }

    @Override
    public Optional<Computer> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Computer> findAll() {
        return new ArrayList<>(storage.values());
    }
}
