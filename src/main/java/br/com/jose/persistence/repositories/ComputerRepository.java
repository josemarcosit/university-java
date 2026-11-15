package br.com.jose.persistence.repositories;

import br.com.jose.shared.model.Computer;
import br.com.jose.shared.model.Reservation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ComputerRepository {
    Computer save(Computer computer);
    Optional<Computer> findById(UUID id);
    List<Computer> findAll();
}