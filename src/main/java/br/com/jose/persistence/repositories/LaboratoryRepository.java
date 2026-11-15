package br.com.jose.persistence.repositories;

import br.com.jose.shared.model.Laboratory;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LaboratoryRepository {
    Laboratory save(Laboratory laboratory);
    Optional<Laboratory> findById(UUID id);
    List<Laboratory> findAll();
}
