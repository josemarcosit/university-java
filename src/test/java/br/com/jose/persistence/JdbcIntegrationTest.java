package br.com.jose.persistence;

import br.com.jose.persistence.repositories.jdbc.*;
import br.com.jose.services.*;
import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Integracao com banco REAL (arquivo temporario @TempDir).
 * Roda junto do mvn test — sem servidor, sem sockets: testa a camada
 * de persistencia diretamente (teste de integracao, nao unitario).
 */
class JdbcIntegrationTest {

    @TempDir
    Path tempDir;

    private UserService userService;
    private ReservationService reservationService;
    private UUID idAna;
    private UUID idBruno;
    private UUID idPc1;

    @BeforeEach
    void setUp() {
        Database.init("jdbc:sqlite:" + tempDir.resolve("test.db")); // banco NOVO a cada teste

        var repos = new RepositoryFactory.Repositories(
                new JdbcUserRepository(), new JdbcLaboratoryRepository(),
                new JdbcComputerRepository(), new JdbcReservationRepository());
        userService = new UserService(repos.users());
        var labService = new LaboratoryService(repos.labs());
        var computerService = new ComputerService(repos.computers(), repos.labs());
        reservationService = new ReservationService(repos.reservations(), repos.users(), repos.computers());

        idAna = userService.registerStudent("Ana Souza", "ana", "senha123", "2024001").getId();
        idBruno = userService.registerStudent("Bruno Lima", "bruno", "senha123", "2024002").getId();
        Laboratory lab = labService.createLaboratory("Lab1", "B", "201");
        idPc1 = computerService.addComputer(lab.getId(), "PC-01").getId();
    }

    @Test
    @DisplayName("Senha SOBREVIVE ao reinicio: login funciona com instancias novas (reidratação)")
    void senhaSobreviveReinicio() {
        // "reinicio": novas instancias de servico sobre o MESMO banco
        var repos2 = new RepositoryFactory.Repositories(
                new JdbcUserRepository(), new JdbcLaboratoryRepository(),
                new JdbcComputerRepository(), new JdbcReservationRepository());
        var userService2 = new UserService(repos2.users());

        User logado = userService2.login("ana", "senha123"); // hash reidratado, nao re-hasheado

        assertEquals(idAna, logado.getId());
        assertEquals("Ana Souza", logado.getFullName());
    }

    @Test
    @DisplayName("Reserva SOBREVIVE ao reinicio")
    void reservaSobreviveReinicio() {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        reservationService.createReservation(idAna, idPc1, start, start.plusHours(2));

        // "reinicio"
        var repos2 = new RepositoryFactory.Repositories(
                new JdbcUserRepository(), new JdbcLaboratoryRepository(),
                new JdbcComputerRepository(), new JdbcReservationRepository());
        var rs2 = new ReservationService(repos2.reservations(), repos2.users(), repos2.computers());

        var reservas = rs2.listByStudent(idAna);
        assertEquals(1, reservas.size());
        assertEquals("PC-01", reservas.get(0).getComputer().getTag());
    }

   
@Test
@DisplayName("Duas instancias independentes: apenas uma reserva e um conflito")
void transacaoImpedeDuplicataEntreProcessos() throws Exception {

    var repos2 = new RepositoryFactory.Repositories(
            new JdbcUserRepository(),
            new JdbcLaboratoryRepository(),
            new JdbcComputerRepository(),
            new JdbcReservationRepository()
    );

    var rs2 = new ReservationService(
            repos2.reservations(),
            repos2.users(),
            repos2.computers()
    );

    LocalDateTime start = LocalDateTime.now().plusHours(1);
    LocalDateTime end = start.plusHours(2);

    CountDownLatch portao = new CountDownLatch(1);

    ExecutorService pool = Executors.newFixedThreadPool(2);

    AtomicInteger sucessos = new AtomicInteger();
    AtomicInteger conflitos = new AtomicInteger();

    Future<?> f1 = pool.submit(() -> {
        portao.await();

        try {
            reservationService.createReservation(
                    idAna, idPc1, start, end
            );
            sucessos.incrementAndGet();

        } catch (DomainException e) {
            conflitos.incrementAndGet();
        }

        return null;
    });

    Future<?> f2 = pool.submit(() -> {
        portao.await();

        try {
            rs2.createReservation(
                    idBruno, idPc1, start, end
            );
            sucessos.incrementAndGet();

        } catch (DomainException e) {
            conflitos.incrementAndGet();
        }

        return null;
    });

    portao.countDown();

    try {
        f1.get(10, TimeUnit.SECONDS);
        f2.get(10, TimeUnit.SECONDS);
    } finally {
        pool.shutdownNow();
    }

    assertEquals(1, sucessos.get(),
            "Exatamente uma reserva deve ser aceita");

    assertEquals(1, conflitos.get(),
            "Exatamente uma tentativa deve receber conflito");

    long ativas = reservationService.listAll()
            .stream()
            .filter(Reservation::isActive)
            .count();

    assertEquals(1, ativas,
            "O banco deve possuir somente uma reserva ativa");
}

}
