package br.com.jose.process;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * Criacao e gerenciamento de processos com ProcessBuilder.
 *
 * A JVM nao consegue "entrar" dentro do servidor — ela so pode:
 *   1. iniciar o processo (start)
 *   2. escrever no STDIN dele   (getOutputStream)
 *   3. ler o STDOUT/STDERR dele (getInputStream / getErrorStream)
 *   4. esperar ele morrer       (waitFor)
 *   5. mata-lo                  (destroy / destroyForcibly)
 */
public class ProcessDemo {

    public static void main(String[] args) throws Exception {
        String classpath = "target/classes";

        // ------------------------------------------------------------------
        // 1) INICIAR O SERVIDOR
        // ------------------------------------------------------------------
        ProcessBuilder serverPb = new ProcessBuilder(
                "java", "-cp", classpath,
                "br.com.jose.server.Server");

        Process server = serverPb.start(); // o SO cria um processo novo
        System.out.println("[LAUNCHER] Servidor iniciado, PID = " + server.pid());

        // Envia comandos para o TECLADO do servidor (stdin dele).
        // getOutputStream() do processo = ENTRADA dele. Parece invertido, mas faz
        // sentido: e um pipe; escrevemos na ponta de fora, ele le na ponta de dentro.
        try (BufferedWriter serverStdin = new BufferedWriter(
                new OutputStreamWriter(server.getOutputStream()))) {
            serverStdin.write("status\n");
            serverStdin.write("comando-invalido\n");   // para ver o tratamento
            serverStdin.write("shutdown\n");
        } // fechar o writer tambem fecha o stdin do servidor

        // 2) LER A SAIDA DO SERVIDOR ATE ELE MORRER (EOF)
        //    Se NAO drenarmos stdout/stderr enquanto o processo vive, o buffer
        //    do pipe enche (tipicamente ~8KB) e o processo TRAVA esperando
        //    alguem ler — classico "pipe deadlock". Estamos lendo ate o fim, ok.
        try (BufferedReader serverOut = new BufferedReader(
                new InputStreamReader(server.getInputStream()))) {
            serverOut.lines()
                    .forEach(l -> System.out.println("  [stdout servidor] " + l));
        }

        int serverExitCode = server.waitFor(); // bloqueia ate o processo morrer
        System.out.println("[LAUNCHER] Servidor encerrou com codigo " + serverExitCode);

        // ------------------------------------------------------------------
        // 3) INICIAR VARIOS CLIENTES EM PARALELO
        // ------------------------------------------------------------------
        List<Process> clients = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            ProcessBuilder clientPb = new ProcessBuilder(
                    "java", "-cp", classpath,
                    "br.com.jose.client.Client", "Aluno-" + i);
            clientPb.redirectErrorStream(true); // junta stderr no stdout: 1 pipe so
            clients.add(clientPb.start());      // cada start() = JVM nova = PID novo
        }

        for (Process c : clients) {
            try (BufferedReader out = new BufferedReader(
                    new InputStreamReader(c.getInputStream()))) {
                out.lines().forEach(l -> System.out.println("  [stdout cliente] " + l));
            }
        }
        for (int i = 0; i < clients.size(); i++) {
            int code = clients.get(i).waitFor();
            System.out.println("[LAUNCHER] Cliente " + (i + 1) + " (PID "
                    + clients.get(i).pid() + ") encerrou com codigo " + code);
        }

        // ------------------------------------------------------------------
        // 4) INFORMACOES DO PROPRIO PROCESSO (tambem somos um processo!)
        // ------------------------------------------------------------------
        ProcessHandle self = ProcessHandle.current();
        System.out.println("[LAUNCHER] Meu PID: " + self.pid());
        System.out.println("[LAUNCHER] Meu comando: " + self.info().command().orElse("?"));
        System.out.println("[LAUNCHER] CPU disponivel: "
                + Runtime.getRuntime().availableProcessors() + " nucleos");
    }
}