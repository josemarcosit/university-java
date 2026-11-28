package br.com.jose.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Menu interativo do aluno. Traduz escolhas do usuario em comandos do
 * protocolo e apresenta as respostas. NAO sabe nada de sockets —
 * so fala com SocketConnection (que so fala linhas de texto).
 */
public class ConsoleMenu {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final SocketConnection conn;
    private final BufferedReader console = new BufferedReader(new InputStreamReader(System.in));
    private boolean loggedIn = false;
    private String userName = "";

    public ConsoleMenu(SocketConnection conn) {
        this.conn = conn;
    }

    public void run() throws IOException {
        System.out.println(readGreeting());
        boolean running = true;
        while (running) {
            printOptions();
            String choice = console.readLine();
            if (choice == null) break; // Ctrl+D / Ctrl+Z: fim da entrada

            switch (choice.trim()) {
                case "1" -> doLogin();
                case "2" -> doListLabs();
                case "3" -> doListAvailable();
                case "4" -> doReserve();
                case "5" -> doMyReservations();
                case "0" -> {
                    sendAndPrint("BYE");
                    running = false;
                }
                default -> System.out.println("Opcao invalida.");
            }
        }
    }

    private void printOptions() {
        System.out.println("\n===== MENU (" + (loggedIn ? userName : "deslogado") + ") =====");
        System.out.println("1 - Login");
        System.out.println("2 - Listar laboratorios");
        System.out.println("3 - Listar computadores disponiveis");
        System.out.println("4 - Fazer reserva");
        System.out.println("5 - Minhas reservas");
        System.out.println("0 - Sair");
        System.out.print("Escolha: ");
    }

    private void doLogin() throws IOException {
        System.out.print("Usuario: ");
        String user = console.readLine();
        System.out.print("Senha: ");
        String pass = console.readLine();

        String response = sendAndPrint("LOGIN " + user + " " + pass);
        if (response != null && response.startsWith("OK")) {
            loggedIn = true;
            userName = extractField(response, "NAME=");
        }
    }

    private void doListLabs() throws IOException {
        sendAndPrint("LIST_LABS");
    }

    private void doListAvailable() throws IOException {
        System.out.print("Nome do laboratorio: ");
        String lab = console.readLine();
        sendAndPrint("LIST_AVAILABLE " + lab.trim());
    }

    private void doReserve() throws IOException {
        if (!requireLogin()) return;
        System.out.print("Laboratorio: ");
        String lab = console.readLine();
        System.out.print("Computador (tag): ");
        String tag = console.readLine();
        System.out.print("Inicio (yyyy-MM-ddTHH:mm, ex 2026-11-14T15:00): ");
        String start = console.readLine();
        System.out.print("Fim (yyyy-MM-ddTHH:mm): ");
        String end = console.readLine();

        // validacao CLIENT-side: formato, antes de gastar rede
        try {
            LocalDateTime.parse(start.trim(), FMT);
            LocalDateTime.parse(end.trim(), FMT);
        } catch (Exception e) {
            System.out.println("Datas invalidas. Use o formato yyyy-MM-ddTHH:mm");
            return;
        }
        sendAndPrint("RESERVE " + lab.trim() + " " + tag.trim() + " " + start.trim() + " " + end.trim());
    }

    private void doMyReservations() throws IOException {
        if (!requireLogin()) return;
        sendAndPrint("MY_RESERVATIONS");
    }

    private boolean requireLogin() {
        if (!loggedIn) {
            System.out.println("Faca login primeiro (opcao 1).");
            return false;
        }
        return true;
    }

    /** Envia comando, recebe resposta, imprime. Retorna a resposta bruta. */
    private String sendAndPrint(String command) throws IOException {
        conn.send(command);
        String response = conn.receive();
        if (response == null) { // servidor fechou a conexao
            System.out.println("! Conexao encerrada pelo servidor.");
            return null;
        }
        if (response.startsWith("ERROR")) {
            System.out.println("! " + response); // ja vem com codigo + mensagem
        } else {
            prettyPrint(response);
        }
        return response;
    }

    private String readGreeting() throws IOException {
        String greeting = conn.receive();
        return greeting != null ? greeting : "(sem mensagem de boas-vindas)";
    }

    private void prettyPrint(String response) {
        String body = response.length() > 3 ? response.substring(3) : "";
        if (body.contains("|") || body.contains(";")) {
            // formata registros e campos para leitura humana
            for (String record : body.trim().split("\\|")) {
                System.out.println("  " + record.replace(";", " | "));
            }
        } else {
            System.out.println(body.trim());
        }
    }

    private String extractField(String response, String key) {
        for (String field : response.split("[ ;]")) {
            if (field.startsWith(key)) {
                return field.substring(key.length());
            }
        }
        return "";
    }
}