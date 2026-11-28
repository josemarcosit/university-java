package br.com.jose.shared.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Registro centralizado das operacoes relevantes para auditoria.
 * Nunca recebe ou grava senhas.
 */
public final class OperationLogger {

    private static final Logger LOGGER = Logger.getLogger("br.com.jose.audit");

    static {
        LOGGER.setUseParentHandlers(false);
        LOGGER.setLevel(Level.INFO);
        try {
            Path logDirectory = Path.of("logs");
            Files.createDirectories(logDirectory);
            FileHandler fileHandler = new FileHandler(
                    logDirectory.resolve("university.log").toString(),
                    1_000_000,
                    3,
                    true);
            fileHandler.setFormatter(new Formatter() {
                @Override
                public String format(LogRecord record) {
                    return Instant.now() + " "
                            + record.getLevel() + " "
                            + record.getMessage() + System.lineSeparator();
                }
            });
            LOGGER.addHandler(fileHandler);
        } catch (IOException | SecurityException e) {
            LOGGER.log(Level.WARNING, "Nao foi possivel criar o log de auditoria", e);
        }
    }

    private OperationLogger() {
    }

    public static void operation(String message) {
        LOGGER.log(Level.INFO, message);
    }

    public static void warning(String message) {
        LOGGER.log(Level.WARNING, message);
    }

    public static void error(String message, Throwable throwable) {
        LOGGER.log(Level.SEVERE, message, throwable);
    }
}
