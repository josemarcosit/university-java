
package br.com.jose.persistence.repositories.jdbc;

import br.com.jose.persistence.Database;
import br.com.jose.persistence.repositories.LaboratoryRepository;
import br.com.jose.shared.model.Laboratory;

import java.sql.*;
import java.util.*;

public class JdbcLaboratoryRepository implements LaboratoryRepository {

    @Override
    public Laboratory save(Laboratory laboratory) {
        String sql = """
            INSERT INTO laboratories (id, name, building, room)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                name = excluded.name,
                building = excluded.building,
                room = excluded.room
            """;

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, laboratory.getId().toString());
            ps.setString(2, laboratory.getName());
            ps.setString(3, laboratory.getBuilding());
            ps.setString(4, laboratory.getRoom());

            ps.executeUpdate();

            return laboratory;

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Falha ao gravar laboratório.", e);
        }
    }

    @Override
    public Optional<Laboratory> findById(UUID id) {
        String sql = """
            SELECT * FROM laboratories WHERE id = ?
            """;

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, id.toString());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapLaboratory(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Falha ao buscar laboratório.", e);
        }

        return Optional.empty();
    }

    @Override
    public List<Laboratory> findAll() {
        String sql = """
            SELECT * FROM laboratories
            ORDER BY name
            """;

        List<Laboratory> result = new ArrayList<>();

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                result.add(mapLaboratory(rs));
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Falha ao consultar laboratórios.", e);
        }

        return result;
    }

    /**
     * Reidratação do laboratório a partir dos dados do banco.
     */
    private Laboratory mapLaboratory(ResultSet rs) throws SQLException {
        return new Laboratory(
                UUID.fromString(rs.getString("id")),
                rs.getString("name"),
                rs.getString("building"),
                rs.getString("room")
        );
    }
}
