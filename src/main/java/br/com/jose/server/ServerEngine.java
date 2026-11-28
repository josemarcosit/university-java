package br.com.jose.server;

import br.com.jose.services.*;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Infra do servidor TCP, separada do main para ser TESTAVEL:
 * os testes instanciam o engine, conectam clientes de verdade
 * e chamam shutdown() no fim. Server.main virou um thin shell.
 */
public class ServerEngine {

    private final ServerSocket serverSocket;
    private final ExecutorService pool;
    private final ConnectionMonitor monitor = new ConnectionMonitor();
    private final int idleTimeoutMs;

    public ServerEngine(int port, int poolSize,
                        UserService userService, LaboratoryService laboratoryService,
                        ComputerService computerService, ReservationService reservationService,
                        int idleTimeoutMs) throws IOException {
        this.serverSocket = new ServerSocket(port); // port=0 -> porta efemera aleatoria!
        this.pool = Executors.newFixedThreadPool(poolSize);
        this.idleTimeoutMs = idleTimeoutMs;

        Thread acceptLoop = new Thread(() -> acceptLoop(userService, laboratoryService,
                computerService, reservationService), "server-accept-loop");
        acceptLoop.setDaemon(true);
        acceptLoop.start();
    }

    /** @return porta real alocada (quando pedida a porta 0) */
    public int port() {
        return serverSocket.getLocalPort();
    }

    public int activeConnections() {
        return monitor.count();
    }

    private void acceptLoop(UserService us, LaboratoryService ls,
                            ComputerService cs, ReservationService rs) {
        while (!serverSocket.isClosed()) {
            try {
                Socket socket = serverSocket.accept();
                socket.setSoTimeout(idleTimeoutMs);
                pool.submit(new ConnectionHandler(socket, us, ls, cs, rs, monitor));
            } catch (SocketException e) {
                if (serverSocket.isClosed()) break; // shutdown gracioso
                e.printStackTrace();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /** Desliga: para de aceitar, fecha sockets abertos, espera handlers. */
    public void shutdown() throws IOException {
        serverSocket.close();
            monitor.closeAll(); // << fecha sockets de clientes conectados (ver §5)
        pool.shutdown();
        try {
            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) pool.shutdownNow();
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}