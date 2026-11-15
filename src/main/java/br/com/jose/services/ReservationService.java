package br.com.jose.services;

import br.com.jose.persistence.repositories.ComputerRepository;
import br.com.jose.persistence.repositories.ReservationRepository;
import br.com.jose.persistence.repositories.UserRepository;
import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.Computer;
import br.com.jose.shared.model.Reservation;
import br.com.jose.shared.model.Student;
import br.com.jose.shared.model.User;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final ComputerRepository computerRepository;

    public ReservationService(ReservationRepository reservationRepository,
                              UserRepository userRepository,
                              ComputerRepository computerRepository) {
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.computerRepository = computerRepository;
    }

    /**
     * RN-01: só aluno autenticado reserva.
     * RN-02: computador deve existir e estar AVAILABLE.
     * RN-03: não pode existir reserva ATIVA sobreposta no mesmo computador.     *
     */
    public Reservation createReservation(UUID userId, UUID computerId,
                                         LocalDateTime start, LocalDateTime end) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException("Usuário não encontrado."));
        if (!(user instanceof Student student)) {
            throw new DomainException("Apenas alunos podem criar reservas.");
        }

        Computer computer = computerRepository.findById(computerId)
                .orElseThrow(() -> new DomainException("Computador não encontrado."));
        if (!computer.isAvailable()) {
            throw new DomainException("Computador " + computer.getTag() + " não está disponível.");
        }

        boolean conflict = reservationRepository.findActiveByComputer(computerId).stream()
                .anyMatch(r -> r.overlaps(start, end));
        if (conflict) {
            throw new DomainException(
                    "Conflito: já existe reserva ativa para " + computer.getTag() + " nesse horário.");
        }

        return reservationRepository.save(new Reservation(student, computer, start, end));
    }

    public void cancelReservation(UUID reservationId) {
        Reservation reservation = reservationRepository.findAll().stream()
                .filter(r -> r.getId().equals(reservationId))
                .findFirst()
                .orElseThrow(() -> new DomainException("Reserva não encontrada."));
        reservation.cancel();
    }

    public List<Reservation> listByStudent(UUID studentId) {
        return reservationRepository.findByStudent(studentId);
    }

    public List<Reservation> listAll() {
        return reservationRepository.findAll();
    }
}