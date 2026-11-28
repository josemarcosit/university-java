package br.com.jose.server;

import br.com.jose.persistence.RepositoryFactory;
import br.com.jose.persistence.repositories.memory.*;
import br.com.jose.services.*;
import br.com.jose.shared.model.*;
import br.com.jose.shared.protocol.Protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Servidor TCP (CONCORRENTE com Thread Pool)
 *
 * pool.submit(handler) — varios clientes simultaneos.
 *
 * Shutdown gracioso: digitar "shutdown" no console do servidor
 * (ou Ctrl+C) encerra: so deixa de aceitar conexoes novas, espera
 * handlers em andamento terminarem (timeout), entao libera a porta.
 */
public class Server {

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : Protocol.DEFAULT_PORT;
        int poolSize = args.length > 1
                ? Integer.parseInt(args[1])
                : Runtime.getRuntime().availableProcessors();

        var userRepo = new InMemoryUserRepository();
        var labRepo = new InMemoryLaboratoryRepository();
        var computerRepo = new InMemoryComputerRepository();
        var reservationRepo = new InMemoryReservationRepository();

        RepositoryFactory.Repositories repos =
                (args.length > 2 && "sqlite".equalsIgnoreCase(args[2]))
                        ? RepositoryFactory.sqlite("university.db")
                        : RepositoryFactory.memory();

        var userService = new UserService(repos.users());
        var laboratoryService = new LaboratoryService(repos.labs());
        var computerService = new ComputerService(repos.computers(), repos.labs());
        var reservationService = new ReservationService(repos.reservations(), repos.users(), repos.computers());

        seedDemoData(userService, laboratoryService, computerService);

        // --- infra de concorrencia ---
        ConnectionMonitor monitor = new ConnectionMonitor();
        ExecutorService pool = Executors.newFixedThreadPool(poolSize);

        System.out.println("==========================================");
        System.out.println("  University Network System - SERVIDOR");
        System.out.println("  PID: " + ProcessHandle.current().pid()
                + " | porta " + port);
        System.out.println("  MODO: concorrente | pool de " + poolSize
                + " threads | nucleos: " + Runtime.getRuntime().availableProcessors());
        System.out.println("  Digite 'shutdown' no console para desligar.");
        System.out.println("==========================================");

        try (ServerSocket serverSocket = new ServerSocket(port)) {

            // Thread daemon: vigia o console do servidor para o comando 'shutdown'
            Thread consoleWatcher = new Thread(() -> watchConsole(serverSocket));
            consoleWatcher.setDaemon(true); // nao impede a JVM de sair
            consoleWatcher.start();

            while (!serverSocket.isClosed()) {
                try {
                    Socket socket = serverSocket.accept(); // bloqueia (mesmo de antes)
                    System.out.println("[SERVIDOR] Nova conexao de "
                            + socket.getRemoteSocketAddress()
                            + " | conexoes ativas: " + (monitor.count() + 1));

                    pool.submit(new ConnectionHandler(socket, userService,
                            laboratoryService, computerService,
                            reservationService, monitor));
                } catch (SocketException e) {
                    if (serverSocket.isClosed()) {
                        System.out.println("[SERVIDOR] Socket fechado — saindo do accept loop.");
                        break; // shutdown gracioso solicitado
                    }
                    throw e; // erro real de rede: deixa propagar
                }
            }

            gracefulShutdown(pool);
        }
    }

    private static void watchConsole(ServerSocket serverSocket) {
        try (BufferedReader sysin = new BufferedReader(new InputStreamReader(System.in))) {
            String line;
            while ((line = sysin.readLine()) != null) {
                if ("shutdown".equalsIgnoreCase(line.trim())) {
                    System.out.println("[SERVIDOR] Shutdown solicitado pelo operador.");
                    serverSocket.close(); // accept() desperta com SocketException -> break
                    return;
                }
            }
        } catch (IOException e) {
            System.err.println("[SERVIDOR] Erro lendo console: " + e.getMessage());
        }
    }

    /**
     * Ordem correta de desligamento de um pool:
     * 1) shutdown()      — recusa tarefas NOVAS; as em andamento terminam normalmente
     * 2) awaitTermination — da tempo de terminarem (aqui, 10s)
     * 3) shutdownNow()   — desiste: interrompe as que sobraram
     */
    private static void gracefulShutdown(ExecutorService pool) {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                System.out.println("[SERVIDOR] Timeout aguardando handlers; forçando.");
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt(); // boa pratica: restaurar o interrupt
        }
        System.out.println("[SERVIDOR] Pool encerrado. Tchau!");
    }

    private static void seedDemoData(UserService userService,
                                     LaboratoryService laboratoryService,
                                     ComputerService computerService) {
        try {
            userService.registerStudent("Ana Souza", "ana.souza", "senha123", "2024001");
            userService.registerAdministrator("Carlos Admin", "carlos.admin", "admin456", "DCOMP");

            Laboratory lab = laboratoryService.createLaboratory("Lab1", "B", "201");
            computerService.addComputer(lab.getId(), "LAB01-PC01");
            computerService.addComputer(lab.getId(), "LAB01-PC02");
            Computer pc3 = computerService.addComputer(lab.getId(), "LAB01-PC03");
            computerService.changeStatus(pc3.getId(),
                    br.com.jose.shared.enums.ComputerStatus.MAINTENANCE);
            System.out.println("[SERVIDOR] Dados de demonstracao carregados.");
        } catch (Exception e) {
            System.out.println("[SERVIDOR] Seed falhou (ignorando): " + e.getMessage());
        }
    }
}