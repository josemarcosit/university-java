package br.com.jose.server;

import br.com.jose.persistence.repositories.memory.*;
import br.com.jose.services.*;
import br.com.jose.shared.model.*;
import br.com.jose.shared.protocol.Protocol;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Servidor TCP
 *
 * Atende UM cliente por vez.
 * Conecte um segundo cliente enquanto o primeiro esta ativo e ele
 * ficara ESPERANDO no backlog
 * *
 */
public class Server {

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : Protocol.DEFAULT_PORT;

        var userRepo = new InMemoryUserRepository();
        var labRepo = new InMemoryLaboratoryRepository();
        var computerRepo = new InMemoryComputerRepository();
        var reservationRepo = new InMemoryReservationRepository();

        var userService = new UserService(userRepo);
        var laboratoryService = new LaboratoryService(labRepo);
        var computerService = new ComputerService(computerRepo, labRepo);
        var reservationService = new ReservationService(reservationRepo, userRepo, computerRepo);

        seedDemoData(userService, laboratoryService, computerService);

        // --- socket de escuta ---
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("==========================================");
            System.out.println("  University Network System - SERVIDOR");
            System.out.println("  PID: " + ProcessHandle.current().pid()
                    + " | ouvindo na porta " + port);
            System.out.println("  MODO: sequencial (1 cliente por vez)");
            System.out.println("==========================================");

            while (true) {
                Socket socket = serverSocket.accept(); // BLOQUEIA ate um cliente conectar
                System.out.println("[SERVIDOR] Nova conexao de " + socket.getRemoteSocketAddress());

                new ConnectionHandler(socket, userService, laboratoryService,
                        computerService, reservationService).run();
            }
        }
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
            Computer manutencao = computerService.addComputer(lab.getId(), "LAB01-PC03");
            computerService.changeStatus(manutencao.getId(),
                    br.com.jose.shared.enums.ComputerStatus.MAINTENANCE);
            System.out.println("[SERVIDOR] Dados de demonstracao carregados.");
        } catch (Exception e) {
            System.out.println("[SERVIDOR] Seed falhou (ignorando): " + e.getMessage());
        }
    }
}