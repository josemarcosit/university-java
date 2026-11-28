
package br.com.jose.persistence.repositories.jdbc;

import br.com.jose.persistence.Database;
import br.com.jose.persistence.repositories.ComputerRepository;
import br.com.jose.shared.enums.ComputerStatus;
import br.com.jose.shared.model.Computer;

import java.sql.*;
import java.util.*;

public class JdbcComputerRepository implements ComputerRepository {

    @Override
    public Computer save(Computer computer, UUID laboratoryId) {
        String sql = """
            INSERT INTO computers (id, lab_id, tag, status)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                status = excluded.status
            """;

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, computer.getId().toString());
            ps.setString(2, laboratoryId.toString());
            ps.setString(3, computer.getTag());
            ps.setString(4, computer.getStatus().name());

            ps.executeUpdate();

            return computer;

        } catch (SQLException e) {
            System.err.println("ERRO SQL AO GRAVAR COMPUTADOR:");
            System.err.println("Mensagem: " + e.getMessage());
            System.err.println("Código: " + e.getErrorCode());
            System.err.println("SQL State: " + e.getSQLState());

            e.printStackTrace();

            throw new RuntimeException(
                    "Falha ao gravar computador.", e);
        }
    }

    @Override
    public void updateStatus(UUID computerId, ComputerStatus status) {
        String sql = "UPDATE computers SET status = ? WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, computerId.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao atualizar status do computador.", e);
        }
    }

    @Override
    public Optional<Computer> findById(UUID id) {
        String sql = """
            SELECT * FROM computers WHERE id = ?
            """;

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, id.toString());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapComputer(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Falha ao buscar computador.", e);
        }

        return Optional.empty();
    }

    @Override
    public List<Computer> findAll() {
        String sql = """
            SELECT * FROM computers
            ORDER BY tag
            """;

        List<Computer> result = new ArrayList<>();

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                result.add(mapComputer(rs));
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Falha ao consultar computadores.", e);
        }

        return result;
    }

    @Override
    public List<Computer> findByLaboratoryId(UUID laboratoryId) {
        String sql = """
            SELECT * FROM computers
            WHERE lab_id = ?
            ORDER BY tag
            """;

        List<Computer> result = new ArrayList<>();

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, laboratoryId.toString());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapComputer(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Falha ao consultar computadores do laboratório.", e);
        }

        return result;
    }

    /**
     * Reidratação do computador a partir dos dados do banco.
     */
    private Computer mapComputer(ResultSet rs) throws SQLException {
        return new Computer(
                UUID.fromString(rs.getString("id")),
                rs.getString("tag"),
                ComputerStatus.valueOf(rs.getString("status"))
        );
    }
}
