package br.com.jose.persistence.repositories.memory;

import br.com.jose.persistence.repositories.LaboratoryRepository;
import br.com.jose.shared.model.Laboratory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryLaboratoryRepository implements LaboratoryRepository {

    private final Map<UUID, Laboratory> storage = new HashMap<>();

    @Override
    public Laboratory save(Laboratory laboratory) {
        storage.put(laboratory.getId(), laboratory);
        return laboratory;
    }

    @Override
    public Optional<Laboratory> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Laboratory> findAll() {
        return new ArrayList<>(storage.values());
    }
}
