package br.com.jose.persistence;

import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

/**
 * Acesso ao SQLite. Mantemos propositalmente SIMPLES (uma conexao por
 * operacao, try-with-resources): o SQLite cria conexoes baratas e nosso
 * servidor e um unico processo. PROFISSIONAL: pool HikariCP + uma conexao
 * por transacao longa. Registrado como limitacao conhecida.
 */

public final class Database {

    private static SQLiteDataSource dataSource;

    private Database() { }

    public static synchronized void init(String url) {
        SQLiteConfig config = new SQLiteConfig();

        config.enforceForeignKeys(true);

        config.setJournalMode(SQLiteConfig.JournalMode.WAL);

        config.setBusyTimeout(10000);

        config.setTransactionMode(
            SQLiteConfig.TransactionMode.IMMEDIATE
        );

        dataSource = new SQLiteDataSource(config);
        dataSource.setUrl(url);

        runSchema();
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource == null) {
            throw new IllegalStateException(
                "Database.init() nao foi chamado."
            );
        }

        return dataSource.getConnection();
    }

    private static void runSchema() {
        try (InputStream in =
                 Database.class.getResourceAsStream("/schema.sql")) {

            if (in == null) {
                throw new IllegalStateException(
                    "schema.sql nao encontrado no classpath."
                );
            }

            String sql = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8)
            ).lines().collect(Collectors.joining("\n"));

            try (Connection c = getConnection();
                 Statement st = c.createStatement()) {

                for (String statement : sql.split(";")) {
                    if (!statement.isBlank()) {
                        st.execute(statement);
                    }
                }
            }

        } catch (Exception e) {
            throw new IllegalStateException(
                "Falha ao inicializar schema.", e
            );
        }
    }
}
