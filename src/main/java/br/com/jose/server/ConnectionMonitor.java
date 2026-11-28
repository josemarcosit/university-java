package br.com.jose.server;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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

    public void register(String id, String address) {
        active.put(id, new ConnectionInfo(id, address, Instant.now(), "(login pendente)"));
    }

    public void setUser(String id, String username) {
        active.computeIfPresent(id, (k, info) ->
                new ConnectionInfo(info.id(), info.address(), info.connectedAt(), username));
    }

    public void unregister(String id) {
        active.remove(id);
    }

    public List<ConnectionInfo> listActive() {
        return List.copyOf(active.values());
    }

    public int count() {
        return active.size();
    }
}