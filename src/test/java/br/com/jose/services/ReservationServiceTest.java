package br.com.jose.services;

import br.com.jose.persistence.repositories.memory.InMemoryComputerRepository;
import br.com.jose.persistence.repositories.memory.InMemoryLaboratoryRepository;
import br.com.jose.persistence.repositories.memory.InMemoryReservationRepository;
import br.com.jose.persistence.repositories.memory.InMemoryUserRepository;
import br.com.jose.shared.enums.ComputerStatus;
import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.Computer;
import br.com.jose.shared.model.Laboratory;
import br.com.jose.shared.model.Reservation;
import br.com.jose.shared.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ReservationServiceTest {

    private ReservationService reservationService;
    private UserService userService;
    private ComputerService computerService;
    private Student ana;
    private Computer pc1;

    @BeforeEach
    void setUp() {
        var userRepo = new InMemoryUserRepository();
        var labRepo = new InMemoryLaboratoryRepository();
        var computerRepo = new InMemoryComputerRepository();
        var reservationRepo = new InMemoryReservationRepository();

        userService = new UserService(userRepo);
        computerService = new ComputerService(computerRepo, labRepo);
        reservationService = new ReservationService(reservationRepo, userRepo, computerRepo);

        ana = userService.registerStudent("Ana Souza", "ana", "senha123", "2024001");
        Laboratory lab = new Laboratory("Lab 1", "B", "201");
        labRepo.save(lab);
        pc1 = computerService.addComputer(lab.getId(), "PC-01");
    }

    private LocalDateTime agora() {
        return LocalDateTime.now().plusHours(1);
    }

    @Test
    @DisplayName("Deve criar reserva em computador disponível")
    void deveCriarReserva() {
        Reservation r = reservationService.createReservation(
                ana.getId(), pc1.getId(), agora(), agora().plusHours(2));

        assertNotNull(r.getId());
        assertTrue(r.isActive());
        assertEquals(pc1.getId(), r.getComputer().getId());
    }

    @Test
    @DisplayName("Deve REJEITAR resposta de computador em manutenção")
    void deveRejeitarComputadorIndisponivel() {
        computerService.changeStatus(pc1.getId(), ComputerStatus.MAINTENANCE);

        assertThrows(DomainException.class,
                () -> reservationService.createReservation(ana.getId(), pc1.getId(), agora(), agora().plusHours(2)));
    }

    @Test
    @DisplayName("Deve REJEITAR reserva sobreposta no mesmo computador")
    void deveRejeitarReservaSobreposta() {
        reservationService.createReservation(ana.getId(), pc1.getId(), agora(), agora().plusHours(2));

        // Sobreposição parcial (inicia dentro do intervalo existente)
        assertThrows(DomainException.class,
                () -> reservationService.createReservation(ana.getId(), pc1.getId(),
                        agora().plusHours(1), agora().plusHours(3)));
    }

    @Test
    @DisplayName("Deve REJEITAR reserva engolindo um intervalo existente")
    void deveRejeitarIntervaloEnglobante() {
        reservationService.createReservation(ana.getId(), pc1.getId(), agora(), agora().plusHours(2));

        assertThrows(DomainException.class,
                () -> reservationService.createReservation(ana.getId(), pc1.getId(),
                        agora().minusHours(1), agora().plusHours(4)));
    }

    @Test
    @DisplayName("Deve PERMITIR reserva em horário não sobreposto")
    void devePermitirHorarioLivre() {
        reservationService.createReservation(ana.getId(), pc1.getId(), agora(), agora().plusHours(2));

        Reservation r2 = reservationService.createReservation(
                ana.getId(), pc1.getId(), agora().plusHours(3), agora().plusHours(4));

        assertTrue(r2.isActive());
    }

    @Test
    @DisplayName("Reserva cancelada libera o horário para nova reserva")
    void cancelarLiberaHorario() {
        Reservation r1 = reservationService.createReservation(
                ana.getId(), pc1.getId(), agora(), agora().plusHours(2));
        reservationService.cancelReservation(r1.getId());

        assertDoesNotThrow(() -> reservationService.createReservation(
                ana.getId(), pc1.getId(), agora().plusHours(1), agora().plusHours(3)));
    }

    @Test
    @DisplayName("Deve REJEITAR reserva criada por administrador")
    void deveRejeitarReservaPorAdmin() {
        var admin = userService.registerAdministrator("Carlos", "carlos", "x", "DCOMP");

        assertThrows(DomainException.class,
                () -> reservationService.createReservation(admin.getId(), pc1.getId(), agora(), agora().plusHours(1)));
    }

    @Test
    @DisplayName("Deve rejeitar computador inexistente")
    void deveRejeitarComputadorInexistente() {
        assertThrows(DomainException.class,
                () -> reservationService.createReservation(ana.getId(), UUID.randomUUID(), agora(), agora().plusHours(1)));
    }
}
