package br.com.jose.persistence.repositories.jdbc;

import br.com.jose.persistence.Database;
import br.com.jose.services.ReservationService;
import br.com.jose.shared.model.Computer;
import br.com.jose.shared.model.Laboratory;
import br.com.jose.shared.model.Student;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JdbcUserRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void reloadedStudentKeepsIdentityForReservations() {
        Database.init("jdbc:sqlite:" + tempDir.resolve("university.db"));
        var userRepository = new JdbcUserRepository();
        var laboratoryRepository = new JdbcLaboratoryRepository();
        var computerRepository = new JdbcComputerRepository();
        var reservationRepository = new JdbcReservationRepository();

        Student registered = (Student) userRepository.save(
                new Student("Ana Souza", "ana.souza", "senha123", "2024001"));
        Laboratory laboratory = laboratoryRepository.save(new Laboratory("Lab1", "B", "201"));
        Computer computer = computerRepository.save(new Computer("LAB01-PC01"), laboratory.getId());
        Student loggedIn = (Student) userRepository.findByUsername("ana.souza").orElseThrow();

        assertEquals(registered.getId(), loggedIn.getId());

        var reservationService = new ReservationService(
                reservationRepository, userRepository, computerRepository);
        LocalDateTime start = LocalDateTime.of(2026, 11, 14, 15, 0);
        reservationService.createReservation(loggedIn.getId(), computer.getId(), start, start.plusHours(24));

        var persistedReservations = reservationService.listByStudent(loggedIn.getId());
        assertEquals(1, persistedReservations.size());
        assertEquals(loggedIn.getId(), persistedReservations.get(0).getStudent().getId());
    }
}
