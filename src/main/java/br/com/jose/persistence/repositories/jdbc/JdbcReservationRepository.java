package br.com.jose.persistence.repositories.jdbc;

import br.com.jose.persistence.Database;
import br.com.jose.persistence.repositories.ReservationRepository;
import br.com.jose.shared.enums.ReservationStatus;
import br.com.jose.shared.model.*;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class JdbcReservationRepository implements ReservationRepository {

    /**
     * Criacao ATOMICA check-then-act no banco.
     *
     * BEGIN IMMEDIATE: adquire a trava de ESCRITA do SQLite imediatamente.
     * Qualquer outro processo que tente BEGIN IMMEDIATE fica esperando
     * (busy timeout de 5s) ate esta transacao commitar. Logo, o par
     * "SELECT de conflito + INSERT" executa como unidade indivisivel
     * MESMO ENTRE PROCESSOS — exatamente o que o ReentrantLock fazia
     * entre threads (Etapa 5), agora com durabilidade.
     */
    @Override
    public Optional<Reservation> createIfNoConflict(Student student, Computer computer,
                                                    LocalDateTime start, LocalDateTime end) {
        String checkSql = """
            SELECT COUNT(*) FROM reservations
            WHERE computer_id = ? AND status = 'ACTIVE'
              AND start_time < ? AND ? < end_time
            """;
        String insertSql = """
            INSERT INTO reservations (id, student_id, computer_id, start_time, end_time, status)
            VALUES (?, ?, ?, ?, ?, 'ACTIVE')
            """;

        Reservation nova = new Reservation(student, computer, start, end);

        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);          // >>> inicio da transacao
            try (PreparedStatement check = c.prepareStatement(checkSql);
                 PreparedStatement insert = c.prepareStatement(insertSql)) {

                String fim = end.toString();
                String ini = start.toString();
                check.setString(1, computer.getId().toString());
                check.setString(2, fim);   // this.start < otherEnd
                check.setString(3, ini);   // otherStart < this.end
                ResultSet rs = check.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    c.rollback();            // havia conflito: nada gravado
                    return Optional.empty();
                }

                insert.setString(1, nova.getId().toString());
                insert.setString(2, student.getId().toString());
                insert.setString(3, computer.getId().toString());
                insert.setString(4, ini);
                insert.setString(5, fim);
                insert.executeUpdate();

                c.commit();                  // >>> fim da transacao
                return Optional.of(nova);
            } catch (SQLException e) {
                c.rollback();                // QUALQUER falha: desfaz tudo
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao criar reserva.", e);
        }
    }

    @Override
    public Reservation save(Reservation r) {
        String sql = """
            INSERT INTO reservations (id, student_id, computer_id, start_time, end_time, status)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET status = excluded.status
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, r.getId().toString());
            ps.setString(2, r.getStudent().getId().toString());
            ps.setString(3, r.getComputer().getId().toString());
            ps.setString(4, r.getStart().toString());
            ps.setString(5, r.getEnd().toString());
            ps.setString(6, r.getStatus().name());
            ps.executeUpdate();
            return r;
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao gravar reserva.", e);
        }
    }

    @Override
    public List<Reservation> findActiveByComputer(UUID computerId) {
        return query("""
            r.computer_id = ? AND r.status = 'ACTIVE'
            """, computerId.toString());
    }

    @Override
    public List<Reservation> findByStudent(UUID studentId) {
        return query("r.student_id = ?", studentId.toString());
    }

    @Override
    public List<Reservation> findAll() {
        return query(null, null);
    }

    // Reidratação completa: reserva + estudante + computador (3 tabelas).
    private List<Reservation> query(String whereClause, String param) {
        List<Reservation> result = new ArrayList<>();
        String fullSql = """
            SELECT r.*, u.id AS s_id, u.full_name AS s_name, u.username AS s_user, u.password_hash AS s_hash,
                   u.registration_number AS s_reg,
                   c.tag AS c_tag, c.status AS c_status
            FROM reservations r
            JOIN users u     ON u.id = r.student_id
            JOIN computers c ON c.id = r.computer_id
            """ + (whereClause != null ? " WHERE " + whereClause : "");
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(fullSql)) {
            if (param != null) ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Student s = new Student(UUID.fromString(rs.getString("s_id")),
                            rs.getString("s_name"), rs.getString("s_user"),
                            rs.getString("s_hash"), rs.getString("s_reg"), true);
                    Computer pc = new Computer(UUID.fromString(rs.getString("computer_id")),
                            rs.getString("c_tag"),
                            br.com.jose.shared.enums.ComputerStatus.valueOf(rs.getString("c_status")));
                    result.add(new Reservation(
                            UUID.fromString(rs.getString("id")),
                            s, pc,
                            LocalDateTime.parse(rs.getString("start_time")),
                            LocalDateTime.parse(rs.getString("end_time")),
                            ReservationStatus.valueOf(rs.getString("status"))));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Falha na consulta de reservas.", e);
        }
        return result;
    }
}