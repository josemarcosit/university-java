package br.com.jose.persistence.repositories.jdbc;

import br.com.jose.persistence.Database;
import br.com.jose.persistence.repositories.UserRepository;
import br.com.jose.shared.enums.Role;
import br.com.jose.shared.model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JdbcUserRepository implements UserRepository {

    @Override
    public User save(User user) {
        String sql = """
            INSERT INTO users (id, full_name, username, password_hash, role, registration_number, department)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                full_name = excluded.full_name, password_hash = excluded.password_hash
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user.getId().toString());
            ps.setString(2, user.getFullName());
            ps.setString(3, user.getUsername());
            // ⚠ senha: so temos o hash (o User nao expoe a senha bruta — correto!)
            // para regravar um user reidratado, precisamos do hash. Veja nota abaixo da classe.
            ps.setString(4, hashOf(user));
            ps.setString(5, user.getRole().name());
            ps.setString(6, user instanceof Student s ? s.getRegistrationNumber() : null);
            ps.setString(7, user instanceof Administrator a ? a.getDepartment() : null);
            ps.executeUpdate();
            return user;
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao gravar usuario " + user.getUsername(), e);
        }
    }

    @Override
    public Optional<User> findById(UUID id) {
        return queryOne("SELECT * FROM users WHERE id = ?", id.toString());
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return queryOne("SELECT * FROM users WHERE username = ?", username);
    }

    @Override
    public List<User> findAll() {
        List<User> all = new ArrayList<>();
        try (Connection c = Database.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM users")) {
            while (rs.next()) all.add(mapRow(rs));
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao listar usuarios.", e);
        }
        return all;
    }

    // ---------- helpers ----------

    private Optional<User> queryOne(String sql, String param) {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Falha na consulta de usuario.", e);
        }
    }

    /** ResultSet -> entidade. Ponto unico de reidratação (preHashed=true!). */
    private User mapRow(ResultSet rs) throws SQLException {
        UUID id = UUID.fromString(rs.getString("id"));
        String fullName = rs.getString("full_name");
        String username = rs.getString("username");
        String hash     = rs.getString("password_hash");
        Role role       = Role.valueOf(rs.getString("role"));
        return switch (role) {
            case STUDENT -> new Student(id, fullName, username, hash,
                    rs.getString("registration_number"), true);
            case ADMIN   -> new Administrator(id, fullName, username, hash,
                    rs.getString("department"), true);
        };
    }

    /**
     * NOTA DE DESIGN: User protege o hash (encapsulamento), mas o repositorio
     * precisa grava-lo. Em um sistema maior, introduziriamos um metodo
     * package-private ou um 'UserPersistenceSnapshot'. Aqui, usamos reflexao
     * seria overkill; mantemos o hash acessivel apenas para persistencia:
     */
    private String hashOf(User user) {
        // solucao simples e honesta para o portifolio: getter de persistencia
        return user.getPasswordHashForPersistence();
    }
}