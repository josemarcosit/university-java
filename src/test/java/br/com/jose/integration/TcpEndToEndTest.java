package br.com.jose.integration;

import br.com.jose.persistence.repositories.memory.*;
import br.com.jose.server.ServerEngine;
import br.com.jose.services.*;
import br.com.jose.shared.model.*;
import org.junit.jupiter.api.*;

import java.io.*;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * E2E: cliente de verdade (Socket bruto) falando o protocolo com um
 * ServerEngine de verdade, na MESMA JVM do teste, porta efemera.
 * Nada de mocks de rede — este teste e a prova de que Etapas 3-6 funcionam juntas.
 */
class TcpEndToEndTest {

    private ServerEngine engine;
    private UserService userService;
    private UUID idPc1;

    /** Cliente de teste: socket + leitura/escrita de linhas do protocolo. */
    static class TestClient implements AutoCloseable {
        private final Socket socket;
        private final BufferedReader in;
        private final PrintWriter out;

        TestClient(int port) throws IOException {
            this.socket = new Socket("localhost", port);
            socket.setSoTimeout(5_000); // nenhuma espera passa de 5s -> teste nunca trava
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.out = new PrintWriter(socket.getOutputStream(), true);
        }

        void send(String line) { out.println(line); }

        String receive() throws IOException { return in.readLine(); }

        /** Envia e exige resposta na mesma ordem. */
        String ask(String line) throws IOException {
            send(line);
            return receive();
        }

        @Override public void close() throws IOException { socket.close(); }
    }

    @BeforeEach
    void startServer() throws Exception {
        var userRepo = new InMemoryUserRepository();
        var labRepo = new InMemoryLaboratoryRepository();
        var computerRepo = new InMemoryComputerRepository();
        var reservationRepo = new InMemoryReservationRepository();

        userService = new UserService(userRepo);
        var labService = new LaboratoryService(labRepo);
        var computerService = new ComputerService(computerRepo, labRepo);
        var reservationService = new ReservationService(reservationRepo, userRepo, computerRepo);

        userService.registerStudent("Ana Souza", "ana.souza", "senha123", "2024001");
        userService.registerAdministrator("Carlos Admin", "carlos.admin", "admin456", "DCOMP");
        Laboratory lab = labService.createLaboratory("Lab1", "B", "201");
        idPc1 = computerService.addComputer(lab.getId(), "LAB01-PC01").getId();

        // porta 0 = SO escolhe porta livre -> nunca "Address already in use"
        engine = new ServerEngine(0, 4, userService, labService,
                computerService, reservationService, 60_000);
    }

    @AfterEach
    void stopServer() throws IOException {
        if (engine != null) engine.shutdown();
    }

    @Test
    @DisplayName("Fluxo completo: greeting -> login -> reservar -> conflito -> minhas reservas -> bye")
    void fluxoCompletoSobreTcp() throws Exception {
        try (TestClient c = new TestClient(engine.port())) {

            String greeting = c.receive();
            assertTrue(greeting.startsWith("OK"), "servidor deve cumprimentar");

            assertTrue(c.ask("LOGIN ana.souza senha123").startsWith("OK"));
            assertTrue(c.ask("LOGIN ana.souza errada").startsWith("ERROR"));

            String labs = c.ask("LIST_LABS");
            assertTrue(labs.contains("Lab1"));

            LocalDateTime start = LocalDateTime.now().plusHours(1);
            String reserva = c.ask("RESERVE Lab1 LAB01-PC01 " + start + " " + start.plusHours(2));
            assertTrue(reserva.startsWith("OK"), "primeira reserva deve ser aceita: " + reserva);

            String duplicata = c.ask("RESERVE Lab1 LAB01-PC01 " + start.plusMinutes(30) + " " + start.plusHours(3));
            assertTrue(duplicata.startsWith("ERROR CONFLICT"), "sobreposta deve ser rejeitada: " + duplicata);

            assertTrue(c.ask("MY_RESERVATIONS").contains("LAB01-PC01"));

            assertTrue(c.ask("COMANDO-INVENTADO").startsWith("ERROR BAD_REQUEST"));
            assertTrue(c.ask("BYE").startsWith("OK"));
            assertNull(c.receive(), "apos BYE o servidor fecha a conexao");
        }
    }

    @Test
    @DisplayName("Regra de permissao via protocolo: reserva sem login -> UNAUTHORIZED")
    void reservaSemLoginEhRejeitada() throws Exception {
        try (TestClient c = new TestClient(engine.port())) {
            c.receive(); // greeting
            LocalDateTime start = LocalDateTime.now().plusHours(1);
            String resp = c.ask("RESERVE Lab1 LAB01-PC01 " + start + " " + start.plusHours(1));
            assertTrue(resp.startsWith("ERROR"), "sem login nao pode reservar: " + resp);
        }
    }

    @Test
    @DisplayName("SET_STATUS permite apenas administrador e atualiza o computador")
    void setStatusExigeAdmin() throws Exception {
        try (TestClient student = new TestClient(engine.port());
             TestClient admin = new TestClient(engine.port())) {
            student.receive();
            admin.receive();

            assertTrue(student.ask("LOGIN ana.souza senha123").startsWith("OK"));
            assertTrue(admin.ask("LOGIN carlos.admin admin456").startsWith("OK"));

            assertTrue(student.ask("SET_STATUS Lab1 LAB01-PC01 IN_USE")
                    .startsWith("ERROR UNAUTHORIZED"));

            assertEquals("OK", admin.ask("SET_STATUS Lab1 LAB01-PC01 IN_USE"));

            assertTrue(admin.ask("SET_STATUS Lab1 LAB01-PC01 STATUS_INVALID")
                    .startsWith("ERROR BAD_REQUEST"));
        }
    }
}