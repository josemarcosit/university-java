package br.com.jose.persistence.repositories;

import br.com.jose.shared.model.Reservation;
import java.util.Optional;
import br.com.jose.shared.model.*;
import java.time.LocalDateTime;

import java.util.List;
import java.util.UUID;

public interface ReservationRepository {
    Reservation save(Reservation reservation);
    List<Reservation> findActiveByComputer(UUID computerId);
    List<Reservation> findByStudent(UUID studentId);
    List<Reservation> findAll();
    Optional<Reservation> createIfNoConflict(Student student, Computer computer,
                                             LocalDateTime start, LocalDateTime end);
}