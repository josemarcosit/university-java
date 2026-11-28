package br.com.jose.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.Duration;
import java.time.Instant;

/**
 * Servidor do University Network System
 * Executa em sua propria JVM, com PID proprio e memoria isolada.
 */
public class Server {

    public static void main(String[] args) {
        Instant startedAt = Instant.now();

        System.out.println("==========================================");
        System.out.println("  University Network System - SERVIDOR");
        System.out.println("  PID: " + ProcessHandle.current().pid());
        System.out.println("==========================================");
        System.out.println("Comandos disponiveis: 'status' | 'shutdown'");

        // Shutdown hook: executa mesmo se o processo receber Ctrl+C (SIGINT).
        // NAO executa com kill -9 (SIGKILL) — o SO mata sem avisar.
        Runtime.getRuntime().addShutdownHook(new Thread(() ->
                System.out.println("[SERVIDOR] Hook de encerramento executado. Tchau!")));

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
            String line;
            while ((line = reader.readLine()) != null) {   // bloqueia ate chegar linha
                line = line.trim();
                switch (line) {
                    case "status" -> {
                        long uptime = Duration.between(startedAt, Instant.now()).getSeconds();
                        System.out.println("[SERVIDOR] online ha " + uptime + "s | PID "
                                + ProcessHandle.current().pid());
                    }
                    case "shutdown" -> {
                        System.out.println("[SERVIDOR] Desligamento solicitado pelo operador.");
                        System.exit(0); // 0 = encerramento normal
                    }
                    case "" -> { /* ignora linha vazia */ }
                    default -> System.out.println("[SERVIDOR] Comando desconhecido: " + line);
                }
            }
            // Saiu do loop = EOF no stdin (ex.: alguem fechou a entrada do processo)
            System.out.println("[SERVIDOR] Entrada encerrada (EOF). Encerrando com codigo 0.");
        } catch (IOException e) {
            System.err.println("[SERVIDOR] Erro de leitura: " + e.getMessage());
            System.exit(1); // != 0 = encerramento por erro
        }
    }
}