package br.com.jose.persistence.repositories.memory;

import br.com.jose.persistence.repositories.ReservationRepository;
import br.com.jose.shared.model.Reservation;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.Optional;
import br.com.jose.shared.model.*;
import java.time.LocalDateTime;


public class InMemoryReservationRepository implements ReservationRepository {


    private final Map<UUID, Reservation> storage = new ConcurrentHashMap<>();

    @Override
    public Reservation save(Reservation reservation) {
        storage.put(reservation.getId(), reservation);
        return reservation;
    }

    @Override
    public List<Reservation> findActiveByComputer(UUID computerId) {
        return storage.values().stream()
                .filter(Reservation::isActive)
                .filter(r -> r.getComputer().getId().equals(computerId))
                .collect(Collectors.toList());
    }

    @Override
    public List<Reservation> findByStudent(UUID studentId) {
        return storage.values().stream()
                .filter(r -> r.getStudent().getId().equals(studentId))
                .collect(Collectors.toList());
    }

    @Override
    public List<Reservation> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public Optional<Reservation> createIfNoConflict(Student student, Computer computer,
                                                    LocalDateTime start, LocalDateTime end) {
        boolean conflict = findActiveByComputer(computer.getId()).stream()
                .anyMatch(r -> r.overlaps(start, end));
        if (conflict) return Optional.empty();
        Reservation r = new Reservation(student, computer, start, end);
        save(r);
        return Optional.of(r);
    }
}