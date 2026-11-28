package br.com.jose.server;

import br.com.jose.services.*;
import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.*;
import br.com.jose.shared.protocol.Protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

/**
 * Atende UM cliente conectado via TCP.
 * 1. E a fronteira de traducao: TCP <-> servicos.
 *    Os servicos nao sabem que existem sockets.
 * 2. Este handler nao sabe regras de negocio.
 */
public class ConnectionHandler implements Runnable {

    private final Socket socket;
    private final UserService userService;
    private final LaboratoryService laboratoryService;
    private final ComputerService computerService;
    private final ReservationService reservationService;

    private User currentUser; // sessao desta conexao

    public ConnectionHandler(Socket socket,
                             UserService userService,
                             LaboratoryService laboratoryService,
                             ComputerService computerService,
                             ReservationService reservationService) {
        this.socket = socket;
        this.userService = userService;
        this.laboratoryService = laboratoryService;
        this.computerService = computerService;
        this.reservationService = reservationService;
    }

    @Override
    public void run() {
        String clientAddr = socket.getRemoteSocketAddress().toString();
        System.out.println("[HANDLER] Conexao aberta: " + clientAddr);

        try (socket; // fecha o socket no fim (Java 9+: recurso efetivamente final)
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) { // autoflush!

            send(out, Protocol.OK + " Bem-vindo ao University Network System. Faca LOGIN.");

            String line;
            while ((line = in.readLine()) != null) {     // bloqueia ate chegar linha
                System.out.println("[HANDLER] " + clientAddr + " -> " + line);
                boolean keepAlive = handle(line, out);
                if (!keepAlive) {
                    break;
                }
            }
        } catch (IOException e) {
            System.out.println("[HANDLER] Erro de comunicacao com " + clientAddr
                    + ": " + e.getMessage());
        } finally {
            System.out.println("[HANDLER] Conexao encerrada: " + clientAddr);
        }
    }

    /** @return false se o cliente pediu para encerrar (BYE) */
    private boolean handle(String line, PrintWriter out) {
        String[] parts = line.trim().split(" ");
        String command = parts[0].toUpperCase();

        try {
            switch (command) {
                case Protocol.CMD_LOGIN -> doLogin(parts, out);
                case Protocol.CMD_LIST_LABS -> doListLabs(out);
                case Protocol.CMD_LIST_AVAILABLE -> doListAvailable(parts, out);
                case Protocol.CMD_RESERVE -> doReserve(parts, out);
                case Protocol.CMD_MY_RESERVATIONS -> doMyReservations(out);
                case Protocol.CMD_BYE -> {
                    send(out, Protocol.OK + " Ate logo.");
                    return false;
                }
                default -> send(out, Protocol.ERROR + " " + Protocol.BAD_REQUEST
                        + " Comando desconhecido: " + command);
            }
        } catch (DomainException e) {
            send(out, Protocol.ERROR + " " + toProtocolCode(e) + " " + e.getMessage());
        } catch (IllegalArgumentException e) {
            send(out, Protocol.ERROR + " " + Protocol.BAD_REQUEST + " " + e.getMessage());
        } catch (Exception e) { // nunca deixar a thread morrer sem resposta ao cliente
            send(out, Protocol.ERROR + " " + Protocol.INTERNAL + " Erro interno.");
            e.printStackTrace();
        }
        return true;
    }

    // ---------------- comandos ----------------

    private void doLogin(String[] parts, PrintWriter out) {
        requireArgs(parts, 3, "LOGIN <username> <senha>");
        User user = userService.login(parts[1], parts[2]);
        this.currentUser = user;
        send(out, Protocol.OK + " ROLE=" + user.getRole() + ";NAME=" + user.getFullName());
    }

    private void doListLabs(PrintWriter out) {
        List<Laboratory> labs = laboratoryService.listAll();
        if (labs.isEmpty()) {
            send(out, Protocol.OK + " (nenhum laboratorio cadastrado)");
            return;
        }
        StringBuilder sb = new StringBuilder(Protocol.OK);
        for (Laboratory lab : labs) {
            sb.append(' ')
                    .append(lab.getName()).append(Protocol.FIELD)
                    .append(lab.getBuilding()).append(Protocol.FIELD)
                    .append(lab.getRoom()).append(Protocol.RECORD);
        }
        send(out, sb.toString());
    }

    private void doListAvailable(String[] parts, PrintWriter out) {
        requireArgs(parts, 2, "LIST_AVAILABLE <nomeLaboratorio>");
        Laboratory lab = findLab(parts[1]);
        List<Computer> available = lab.availableComputers();
        if (available.isEmpty()) {
            send(out, Protocol.OK + " (nenhum computador disponivel)");
            return;
        }
        StringBuilder sb = new StringBuilder(Protocol.OK);
        for (Computer c : available) {
            sb.append(' ').append(c.getTag()).append(Protocol.RECORD);
        }
        send(out, sb.toString());
    }

    private void doReserve(String[] parts, PrintWriter out) {
        requireLoggedIn();
        requireArgs(parts, 5, "RESERVE <nomeLab> <tagPc> <inicioISO> <fimISO>");

        Laboratory lab = findLab(parts[1]);
        Computer computer = lab.listComputers().stream()
                .filter(c -> c.getTag().equalsIgnoreCase(parts[2]))
                .findFirst()
                .orElseThrow(() -> new DomainException(
                        "Computador nao encontrado no laboratorio " + lab.getName()));

        try {
            LocalDateTime start = LocalDateTime.parse(parts[3]);
            LocalDateTime end = LocalDateTime.parse(parts[4]);
            Reservation r = reservationService.createReservation(
                    currentUser.getId(), computer.getId(), start, end);
            send(out, Protocol.OK + " RESERVATION_ID=" + r.getId());
        } catch (DateTimeParseException e) {
            send(out, Protocol.ERROR + " " + Protocol.BAD_REQUEST
                    + " Data invalida. Formato: 2026-11-14T15:00");
        }
    }

    private void doMyReservations(PrintWriter out) {
        requireLoggedIn();
        List<Reservation> mine = reservationService.listByStudent(currentUser.getId());
        if (mine.isEmpty()) {
            send(out, Protocol.OK + " (nenhuma reserva)");
            return;
        }
        StringBuilder sb = new StringBuilder(Protocol.OK);
        for (Reservation r : mine) {
            sb.append(' ')
                    .append(r.getComputer().getTag()).append(Protocol.FIELD)
                    .append(r.getStart()).append(Protocol.FIELD)
                    .append(r.getEnd()).append(Protocol.FIELD)
                    .append(r.getStatus()).append(Protocol.RECORD);
        }
        send(out, sb.toString());
    }

    // ---------------- helpers ----------------

    private void requireArgs(String[] parts, int expected, String usage) {
        if (parts.length < expected) {
            throw new IllegalArgumentException("Uso correto: " + usage);
        }
    }

    private void requireLoggedIn() {
        if (currentUser == null) {
            throw new DomainException("Faca LOGIN primeiro.");
        }
    }

    private Laboratory findLab(String name) {
        Optional<Laboratory> lab = laboratoryService.listAll().stream()
                .filter(l -> l.getName().equalsIgnoreCase(name))
                .findFirst();
        return lab.orElseThrow(() -> new DomainException("Laboratorio nao encontrado: " + name));
    }

    /** Traduz tipo de excecao em codigo de protocolo (a fronteira de responsabilidades). */
    private String toProtocolCode(DomainException e) {
        String msg = e.getMessage();
        if (msg.contains("nao esta disponivel")) return Protocol.UNAVAILABLE;
        if (msg.contains("Conflito") || msg.contains("sobrepost")) return Protocol.CONFLICT;
        if (msg.contains("nao encontrado")) return Protocol.NOT_FOUND;
        if (msg.contains("LOGIN") || msg.contains("invalidos") || msg.contains("Apenas alunos")) {
            return Protocol.UNAUTHORIZED;
        }
        return Protocol.CONFLICT;
    }

    private void send(PrintWriter out, String line) {
        out.println(line); // println = adiciona \n = fim da mensagem no protocolo
        System.out.println("[HANDLER] <- " + line);
    }
}