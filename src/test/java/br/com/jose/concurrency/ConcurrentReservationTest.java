package br.com.jose.concurrency;

import br.com.jose.persistence.repositories.memory.*;
import br.com.jose.services.*;
import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ETAPA 5 — pos-correcao: sob concorncia real, EXATAMENTE UMA
 * reserva sobreposta deve ser aceita.
 */

class ConcurrentReservationTest {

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

        reservationService = new ReservationService(
                reservationRepo, userRepo, computerRepo
        );

        idAna = userService.registerStudent(
                "Ana Souza", "ana", "senha123", "2024001"
        ).getId();

        idBruno = userService.registerStudent(
                "Bruno Lima", "bruno", "senha123", "2024002"
        ).getId();

        Laboratory lab = new Laboratory("Lab1", "B", "201");
        labRepo.save(lab);

        idPc1 = computerService.addComputer(
                lab.getId(), "PC-01"
        ).getId();

        start = LocalDateTime.now().plusHours(1);
        end = start.plusHours(2);
    }

    @Test
    @DisplayName("EXATAMENTE UMA thread vence a disputa pelo mesmo horario")
    void exatamenteUmaReservaSobrepostaEhAceita() throws Exception {
        int threads = 10;

        CountDownLatch portao = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);

        List<Future<String>> resultados = new ArrayList<>();

        try {
            for (int i = 0; i < threads; i++) {
                UUID quem = i % 2 == 0 ? idAna : idBruno;

                resultados.add(pool.submit(() -> {
                    try {
                        portao.await();

                        reservationService.createReservation(
                                quem, idPc1, start, end
                        );

                        return "OK";

                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(
                                "Thread interrompida", e
                        );

                    } catch (DomainException rejeitado) {
                        return "REJEITADO:" + rejeitado.getMessage();
                    }
                }));
            }

            portao.countDown();

            long vencedoras = 0;
            long rejeitadas = 0;

            for (Future<String> f : resultados) {
                String resultado = f.get(10, TimeUnit.SECONDS);

                if (resultado.equals("OK")) {
                    vencedoras++;
                } else {
                    rejeitadas++;
                }
            }

            assertEquals(
                    1, vencedoras,
                    "apenas UMA thread pode reservar o slot"
            );

            assertEquals(
                    threads - 1, rejeitadas,
                    "todas as demais devem ser rejeitadas por CONFLICT"
            );

        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("100 disputas simultaneas nunca produzem duplicata (estresse)")
    void estresseSemDuplicatas() throws Exception {
        int threads = 100;

        CountDownLatch portao = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(32);

        List<Future<?>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < threads; i++) {
                UUID quem = i % 2 == 0 ? idAna : idBruno;

                futures.add(pool.submit(() -> {
                    try {
                        portao.await();

                        reservationService.createReservation(
                                quem, idPc1, start, end
                        );

                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(
                                "Thread interrompida", e
                        );

                    } catch (DomainException ignorado) {
                        // Rejeição esperada e correta
                    }
                }));
            }

            portao.countDown();

            for (Future<?> f : futures) {
                f.get(30, TimeUnit.SECONDS);
            }

            long ativas = reservationService.listAll()
                    .stream()
                    .filter(Reservation::isActive)
                    .count();

            assertEquals(
                    1, ativas,
                    "sob 100 threads simultaneas, exatamente 1 reserva ativa"
            );

        } finally {
            pool.shutdownNow();
        }
    }
}
