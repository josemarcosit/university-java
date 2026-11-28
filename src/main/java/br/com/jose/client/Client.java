package br.com.jose.client;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * Cliente do University Network System *
 * Executa em JVM propria, isolada do servidor.
 */
public class Client {

    public static void main(String[] args) throws Exception {
        String name;

        if (args.length > 0) {
            name = args[0]; // nome veio por argumento de linha de comando
        } else {
            System.out.print("Digite seu nome: ");
            name = new BufferedReader(new InputStreamReader(System.in)).readLine();
        }

        System.out.println("[CLIENTE] Ola, " + name + "! (PID "
                + ProcessHandle.current().pid() + ")");
        System.out.println("[CLIENTE] Nada mais a fazer.");
        // Sem System.exit: cair do main() tambem encerra com codigo 0.
    }
}