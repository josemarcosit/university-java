package br.com.jose.integration;

import br.com.jose.persistence.repositories.memory.*;
import br.com.jose.server.ServerEngine;
import br.com.jose.services.*;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;


class TcpConcurrencyE2ETest {

    private ServerEngine engine;

    @BeforeEach
    void startServer() throws Exception {
        var userRepo = new InMemoryUserRepository();
        var labRepo = new InMemoryLaboratoryRepository();
        var computerRepo = new InMemoryComputerRepository();
        var reservationRepo = new InMemoryReservationRepository();

        var userService = new UserService(userRepo);
        var laboratoryService = new LaboratoryService(labRepo);
        var computerService = new ComputerService(computerRepo, labRepo);
        var reservationService = new ReservationService(
                reservationRepo, userRepo, computerRepo);

        userService.registerStudent("Ana Souza", "ana.souza", "senha123", "2024001");
        var lab = laboratoryService.createLaboratory("Lab1", "B", "201");
        computerService.addComputer(lab.getId(), "LAB01-PC01");

        engine = new ServerEngine(0, 10, userService, laboratoryService,
                computerService, reservationService, 60_000);
    }

    @AfterEach
    void stopServer() throws Exception {
        if (engine != null) engine.shutdown();
    }

    @Test
    @DisplayName("10 clientes TCP simultaneos disputando o mesmo PC: exatamente 1 OK")
    void dezClientesSimultaneosPelaRede() throws Exception {
        int clientes = 10;
        CountDownLatch prontos = new CountDownLatch(clientes);
        CountDownLatch portao = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(clientes);
        List<Future<String>> respostas = new ArrayList<>();

        try {
            for (int i = 0; i < clientes; i++) {
                respostas.add(pool.submit(() -> {
                    try (TcpEndToEndTest.TestClient c =
                                 new TcpEndToEndTest.TestClient(engine.port())) {
                        c.receive();
                        String login = c.ask("LOGIN ana.souza senha123");
                        if (!login.startsWith("OK")) {
                            throw new AssertionError("Login deveria funcionar: " + login);
                        }
                        prontos.countDown();
                        if (!portao.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("Timeout aguardando os outros clientes.");
                        }

                        LocalDateTime start = LocalDateTime.now().plusHours(1);
                        return c.ask("RESERVE Lab1 LAB01-PC01 "
                                + start + " " + start.plusHours(2));
                    }
                }));
            }

            if (!prontos.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError("Nem todos os clientes conseguiram fazer login.");
            }
            portao.countDown();

            long oks = 0;
            for (Future<String> resposta : respostas) {
                if (resposta.get(15, TimeUnit.SECONDS).startsWith("OK")) oks++;
            }
            assertEquals(1, oks,
                    "pela rede, com threads, locks e repositorios, exatamente 1 vence");
        } finally {
            portao.countDown();
            pool.shutdownNow();
        }
    }
}