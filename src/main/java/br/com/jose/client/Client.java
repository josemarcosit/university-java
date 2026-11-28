package br.com.jose.client;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

/**
 * Cliente TCP
 * Uso: java br.com/jose.client.Client [host] [porta]
 */
public class Client {

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5001;

        System.out.println("[CLIENTE] PID " + ProcessHandle.current().pid()
                + " | conectando em " + host + ":" + port + " ...");

        try (SocketConnection conn = SocketConnection.connect(host, port, 10_000)) {
            System.out.println("[CLIENTE] Conectado!");
            new ConsoleMenu(conn).run();

        } catch (ConnectException e) {
            System.out.println("[CLIENTE] ERRO: servidor nao esta disponivel em "
                    + host + ":" + port + " (connection refused).");
            System.out.println("        Verifique se o servidor esta rodando.");
        } catch (UnknownHostException e) {
            System.out.println("[CLIENTE] ERRO: host desconhecido: " + host);
        } catch (SocketTimeoutException e) {
            System.out.println("[CLIENTE] ERRO: tempo esgotado. Servidor nao respondeu.");
        } catch (IOException e) {
            System.out.println("[CLIENTE] ERRO de comunicacao: " + e.getMessage());
        }

        System.out.println("[CLIENTE] Encerrado.");
    }
}