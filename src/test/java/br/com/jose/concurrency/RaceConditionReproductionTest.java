package br.com.jose.concurrency;

import br.com.jose.persistence.repositories.memory.*;
import br.com.jose.services.*;
import br.com.jose.shared.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.concurrent.*;

import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 *  REPRODUCAO CONTROLADA DA RACE CONDITION.
 *
 * CountDownLatch = portao: as duas threads esperam nele.
 * Quando countDown() dispara, AMBAS correm para createReservation
 * ao mesmo tempo. Sem sincronizacao, e ambas passam na verificacao
 * antes de qualquer uma gravar -> reserva duplicada.
 *
 * ⚠ ANTES DA CORRECAO (Etapa 4): este teste PASSES -> demonstra o bug.
 * ⚠ DEPOIS DA CORRECAO (fim desta etapa): ele DEVE FALHAR -> bug morto.
 *   Por isso ficara com @Disabled ao final. Ver ConcurrentReservationTest.
 */
class RaceConditionReproductionTest {

    private ReservationService reservationService;
    private UUID idAna;
    private UUID idBruno;
    private UUID idPc1;
    private LocalDateTime start;
    private LocalDateTime end;

    @BeforeEach
    void setUp() {
        var userRepo = new InMemoryUserRepository();
        var labRepo = new InMemoryLaboratoryRepository();
        var computerRepo = new InMemoryComputerRepository();
        var reservationRepo = new InMemoryReservationRepository();

        var userService = new UserService(userRepo);
        var computerService = new ComputerService(computerRepo, labRepo);
        reservationService = new ReservationService(reservationRepo, userRepo, computerRepo);

        idAna = userService.registerStudent("Ana Souza", "ana", "senha123", "2024001").getId();
        idBruno = userService.registerStudent("Bruno Lima", "bruno", "senha123", "2024002").getId();
        Laboratory lab = new Laboratory("Lab1", "B", "201");
        labRepo.save(lab);
        idPc1 = computerService.addComputer(lab.getId(), "PC-01").getId();

        start = LocalDateTime.now().plusHours(1);
        end = start.plusHours(2);
    }

    @Test
    @DisplayName("BUG: dois clientes simultaneos reservam o MESMO PC e AMBOS conseguem")
    void doisClientesSimultaneos_ambosConseguem() throws Exception {
        CountDownLatch portao = new CountDownLatch(1);

        // Cada tentativa: espera o portao abrir, entao tenta reservar.
        // Conseguiu -> devolve a reserva. Rejeitado -> devolve null.
        Callable<Reservation> tentativaAna = () -> {
            portao.await();
            try {
                return reservationService.createReservation(idAna, idPc1, start, end);
            } catch (Exception rejeitado) {
                return null;
            }
        };

        Callable<Reservation> tentativaBruno = () -> {
            portao.await();
            try {
                return reservationService.createReservation(
                        idBruno, idPc1, start, end
                );
            } catch (Exception rejeitado) {
                return null;
            }
        };

        ExecutorService pool = Executors.newFixedThreadPool(2);
        Future<Reservation> f1 = pool.submit(tentativaAna);
        Future<Reservation> f2 = pool.submit(tentativaBruno);

        portao.countDown(); // >>> LIBERA AS DUAS NO MESMO INSTANTE <<<

        Reservation r1 = f1.get(5, TimeUnit.SECONDS);
        Reservation r2 = f2.get(5, TimeUnit.SECONDS);
        pool.shutdown();

        assertNotNull(r1, "thread 1 conseguiu reservar");
        assertNotNull(r2, "thread 2 TAMBEM conseguiu — RACE CONDITION CONFIRMADA");
        assertNotEquals(r1.getId(), r2.getId(), "duas reservas DISTINTAS para o mesmo horario");
    }
}