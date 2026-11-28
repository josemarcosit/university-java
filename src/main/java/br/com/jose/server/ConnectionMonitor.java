package br.com.jose.server;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.net.Socket;
import java.io.IOException;

/**
 * Registra as conexoes ativas do servidor.
 *
 * VARIAS threads (handlers) vao ler e escrever neste mapa AO MESMO TEMPO.
 * Um HashMap comum CORROMPERIA dados sob concorrencia.
 * Então, usamos ConcurrentHashMap como estrutura thread-safe por design.
 */
public class ConnectionMonitor {

    /** Dados imutaveis de uma conexao — registro = thread-safe por natureza. */
    public record ConnectionInfo(String id, String address,
                                 Instant connectedAt, String user) { }

    // chave = id da conexao; valor = info (atualizada no login)
    private final Map<String, ConnectionInfo> active = new ConcurrentHashMap<>();
    private final Map<String, Socket> sockets = new ConcurrentHashMap<>();
    private final AtomicBoolean closing = new AtomicBoolean();

    public synchronized void register(String id, String address) {
        if (closing.get()) return;
        active.put(id, new ConnectionInfo(id, address, Instant.now(), "(login pendente)"));
    }

    public synchronized void register(String id, String address, Socket socket) {
        if (closing.get()) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // A conexao ja esta sendo encerrada pelo monitor.
            }
            return;
        }

        active.put(id, new ConnectionInfo(id, address, Instant.now(), "(login pendente)"));
        sockets.put(id, socket);
    }

    public void setUser(String id, String username) {
        active.computeIfPresent(id, (k, info) ->
                new ConnectionInfo(info.id(), info.address(), info.connectedAt(), username));
    }

    public synchronized void unregister(String id) {
        active.remove(id);
        sockets.remove(id);
    }

    public synchronized void closeAll() {
        closing.set(true);

        for (Socket socket : sockets.values()) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // Continuamos fechando as demais conexoes.
            }
        }

        sockets.clear();
        active.clear();
    }

    public List<ConnectionInfo> listActive() {
        return List.copyOf(active.values());
    }

    public int count() {
        return active.size();
    }
}