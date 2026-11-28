package br.com.jose.persistence.repositories;

import br.com.jose.shared.model.Computer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ComputerRepository {
    Computer save(Computer computer, UUID laboratoryId);
    Optional<Computer> findById(UUID id);
    List<Computer> findAll();
    List<Computer> findByLaboratoryId(UUID laboratoryId);
}