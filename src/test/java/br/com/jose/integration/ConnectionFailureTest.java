package br.com.jose.integration;

import br.com.jose.persistence.repositories.memory.*;
import br.com.jose.server.ServerEngine;
import br.com.jose.services.*;
import org.junit.jupiter.api.*;

import java.io.*;
import java.net.ConnectException;
import java.net.ServerSocket;
import java.net.Socket;
import static org.junit.jupiter.api.Assertions.*;


class ConnectionFailureTest {

    private ServerEngine engine;

    @BeforeEach
    void setUp() throws IOException {
        engine = createEngine(600_000);
    }

    private ServerEngine createEngine(int idleTimeoutMs) throws IOException {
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

        return new ServerEngine(0, 2, userService, laboratoryService,
                computerService, reservationService, idleTimeoutMs);
    }

    @AfterEach
    void tearDown() throws IOException {
        if (engine != null) {
            engine.shutdown();
        }
    }

    @Test
    @DisplayName("Servidor fora do ar: connection refused imediato")
    void servidorForaDoAr() throws IOException {
        // porta efemera obtida e JA fechada -> garantidamente morta
        int deadPort;
        try (ServerSocket s = new ServerSocket(0)) { deadPort = s.getLocalPort(); }
        assertThrows(ConnectException.class, () -> new Socket("localhost", deadPort));
    }

    @Test
    @DisplayName("Servidor morre com cliente conectado: cliente detecta EOF/reset, nao trava")
    void servidorMorreComClienteConectado() throws Exception {
        // engine com idle timeout alto para nao confundir os cenarios
        try (TcpEndToEndTest.TestClient c = new TcpEndToEndTest.TestClient(engine.port())) {
            c.receive();
            c.ask("LOGIN ana.souza senha123");

            engine.shutdown(); // fecha TUDO, incluindo sockets de clientes ativos

            // proxima leitura precisa falhar RAPIDO (EOF -> null, ou reset -> IOException)
            // e nunca ficar esperando o timeout de 5s do socket
            long ini = System.nanoTime();
            boolean closed;
            try {
                closed = c.receive() == null;
            } catch (IOException e) {
                closed = true;
            }
            assertTrue(closed, "servidor fechado deve produzir EOF ou IOException");
            assertTrue(System.nanoTime() - ini < 2_000_000_000L,
                    "deteccao deve ser imediata");
        }
    }

    @Test
    @DisplayName("Cliente ocioso: servidor desconecta apos timeout de inatividade")
    void clienteOciosoDesconectado() throws Exception {
        engine.shutdown();
        engine = createEngine(300); // 300ms de idle!
        try (TcpEndToEndTest.TestClient c = new TcpEndToEndTest.TestClient(engine.port())) {
            c.receive();
            Thread.sleep(500); // ficamos ociosos...
            // ao tentar falar, a conexao ja foi fechada pelo servidor
            c.send("LOGIN ana.souza senha123");
            boolean closed;
            try {
                closed = c.receive() == null;
            } catch (IOException e) {
                closed = true;
            }
            assertTrue(closed, "cliente ocioso deve ser desconectado");
        }
    }
}