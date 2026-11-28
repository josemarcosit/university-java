package br.com.jose.persistence.repositories.jdbc;

import br.com.jose.persistence.Database;
import br.com.jose.services.ComputerService;
import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.Laboratory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.PreparedStatement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcComputerRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void savePersistsLaboratoryId() throws Exception {
        Database.init("jdbc:sqlite:" + tempDir.resolve("university.db"));
        var laboratoryRepository = new JdbcLaboratoryRepository();
        var computerRepository = new JdbcComputerRepository();
        var computerService = new ComputerService(computerRepository, laboratoryRepository);
        Laboratory laboratory = laboratoryRepository.save(new Laboratory("Lab 1", "B", "201"));

        var computer = computerService.addComputer(laboratory.getId(), "PC-01");

        try (var connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT lab_id FROM computers WHERE id = ?")) {
            statement.setString(1, computer.getId().toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                UUID persistedLaboratoryId = UUID.fromString(resultSet.getString("lab_id"));
                assertEquals(laboratory.getId(), persistedLaboratoryId);
            }
        }

        ComputerService reloadedService = new ComputerService(computerRepository, laboratoryRepository);
        assertEquals(computer.getId(), reloadedService.listAvailable(laboratory.getId()).get(0).getId());
        assertEquals(computer.getId(), reloadedService.findByTag(laboratory.getId(), "pc-01").orElseThrow().getId());
        assertThrows(DomainException.class,
                () -> reloadedService.addComputer(laboratory.getId(), "pc-01"));
    }
}
