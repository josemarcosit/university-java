package br.com.jose.shared.model;

import br.com.jose.shared.enums.ReservationStatus;
import br.com.jose.shared.exception.DomainException;

import java.time.LocalDateTime;
import java.util.UUID;

public class Reservation {

    private final UUID id;
    private final Student student;
    private final Computer computer;
    private final LocalDateTime start;
    private final LocalDateTime end;
    private ReservationStatus status;

    public Reservation(Student student, Computer computer, LocalDateTime start, LocalDateTime end) {
        if (student == null || computer == null || start == null || end == null) {
            throw new IllegalArgumentException("Estudante, computador e horários são obrigatórios.");
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("O fim da reserva deve ser após o início.");
        }
        this.id = UUID.randomUUID();
        this.student = student;
        this.computer = computer;
        this.start = start;
        this.end = end;
        this.status = ReservationStatus.ACTIVE;
    }

    /** Reidratação com id e status vindos do banco. */
    public Reservation(UUID id, Student student, Computer computer,
                    LocalDateTime start, LocalDateTime end, ReservationStatus status) {
        if (!end.isAfter(start)) throw new IllegalArgumentException("O fim da reserva deve ser após o início.");
        this.id = id; this.student = student; this.computer = computer;
        this.start = start; this.end = end; this.status = status;
    }

    /**
     * Dois intervalos se sobrepõem quando um começa antes do outro terminar.
     * REGRA DE OURO que evita reservas duplicadas.
     */
    public boolean overlaps(LocalDateTime otherStart, LocalDateTime otherEnd) {
        return this.start.isBefore(otherEnd) && otherStart.isBefore(this.end);
    }

    public void cancel() {
        if (status != ReservationStatus.ACTIVE) {
            throw new DomainException("Apenas reservas ativas podem ser canceladas.");
        }
        this.status = ReservationStatus.CANCELLED;
    }

    public boolean isActive() {
        return status == ReservationStatus.ACTIVE;
    }

    public UUID getId() { return id; }
    public Student getStudent() { return student; }
    public Computer getComputer() { return computer; }
    public LocalDateTime getStart() { return start; }
    public LocalDateTime getEnd() { return end; }
    public ReservationStatus getStatus() { return status; }

    @Override
    public String toString() {
        return "%s reservou %s de %s até %s [%s]".formatted(
                student.getFullName(), computer.getTag(), start, end, status.getLabel());
    }
}
