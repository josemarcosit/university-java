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
import java.util.concurrent.locks.ReentrantLock;

/**
 * Servico de reservas com EXCLUSAO MUTUA.
 *
 * DADOS COMPARTILHADOS: os repositorios (acessados por N threads-handler
 * do pool, uma por cliente conectado).
 * SECAO CRITICA: "verificar conflito + gravar reserva" em createReservation
 * e "localizar + cancelar" em cancelReservation. Sao operacoes
 * check-then-act: se duas threads as executarem intercaladas, o estado
 * interno se corrompe (reservas duplicadas, cancelamentos duplos).
 * GARANTIA: ReentrantLock garante que apenas UMA thread por vez executa
 * a secao critica. O lock e "reentrant": a mesma thread pode pegar o
 * mesmo lock varias vezes sem se bloquear (util se um metodo chamar outro).
 *
 * FAIRNESS: por padrao o lock NAO e justo (pode causar starvation de
 * uma thread sob disputa constante). Construtor com 'true' ativa justica
 * (FIFO) ao custo de alguma performance — decisao documentada abaixo.
 */
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final ComputerRepository computerRepository;

    // Um unico lock para as operacoes de reserva.
    // JUSTIFICATIVA (documentacao de decisao — padrao ADR):
    // as regras de conflito envolvem estado global de reservas (PC X tempo),
    // entao um lock global por servico e simples e correto. Lock por-computador
    // aumentaria paralelismo mas adicionaria complexidade de mapa de locks
    // (e risco de deadlock mal gerenciado). Para a escala deste sistema
    // (laboratorios de faculdade), simplicidade vence.
    private final ReentrantLock reservationLock = new ReentrantLock();

    public ReservationService(ReservationRepository reservationRepository,
                              UserRepository userRepository,
                              ComputerRepository computerRepository) {
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.computerRepository = computerRepository;
    }

    public Reservation createReservation(UUID userId, UUID computerId,
                                         LocalDateTime start, LocalDateTime end) {
        reservationLock.lock();          // >>> ENTRADA NA SECAO CRITICA
        try {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new DomainException("Usuario nao encontrado."));
            if (!(user instanceof Student student)) {
                throw new DomainException("Apenas alunos podem criar reservas.");
            }

            Computer computer = computerRepository.findById(computerId)
                    .orElseThrow(() -> new DomainException("Computador nao encontrado."));
            if (!computer.isAvailable()) {
                throw new DomainException("Computador " + computer.getTag() + " nao esta disponivel.");
            }

            boolean conflict = reservationRepository.findActiveByComputer(computerId).stream()
                    .anyMatch(r -> r.overlaps(start, end));
            if (conflict) {
                throw new DomainException(
                        "Conflito: ja existe reserva ativa para " + computer.getTag() + " nesse horario.");
            }

            return reservationRepository
                    .createIfNoConflict(student, computer, start, end)
                    .orElseThrow(() -> new DomainException(
                            "Conflito: ja existe reserva ativa para " + computer.getTag() + " nesse horario."));
        } finally {
            reservationLock.unlock();  // >>> SAIDA — SEMPRE, mesmo se lançar excecao
        }
    }

    public void cancelReservation(UUID reservationId) {
        reservationLock.lock();
        try {
            Reservation reservation = reservationRepository.findAll().stream()
                    .filter(r -> r.getId().equals(reservationId))
                    .findFirst()
                    .orElseThrow(() -> new DomainException("Reserva nao encontrada."));
            reservation.cancel();
        } finally {
            reservationLock.unlock();
        }
    }

    // Consultas puras: leituras tambem precisam de visao consistente.
    // Mantemos fora do lock de escrita pois so leem; os repositorios
    // sao ConcurrentHashMap (Etapa 4), o que garante leituras seguras.
    public List<Reservation> listByStudent(UUID studentId) {
        return reservationRepository.findByStudent(studentId);
    }

    public List<Reservation> listAll() {
        return reservationRepository.findAll();
    }
}