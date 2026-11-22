package br.com.jose.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Encapsula o socket TCP: conectar, enviar linha, receber linha, fechar.
 * Se a comunicacao falhar, os metodos lancam IOException — quem decide
 * o que fazer (reconectar, avisar o usuario) e o ConsoleMenu.
 */
public class SocketConnection implements AutoCloseable {

    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;

    private SocketConnection(Socket socket) throws IOException {
        this.socket = socket;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        this.out = new PrintWriter(socket.getOutputStream(), true);
    }

    /**
     * @param timeoutMs timeout de CONEXAO e de LEITURA (evita travar para sempre)
     */
    public static SocketConnection connect(String host, int port, int timeoutMs) throws IOException {
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), timeoutMs);
        socket.setSoTimeout(timeoutMs); // recv() tambem expira -> SocketTimeoutException
        return new SocketConnection(socket);
    }

    /** Envia uma linha (o \n e adicionado por println = delimitador do protocolo). */
    public void send(String line) {
        out.println(line);
    }

    /** Le a proxima linha de resposta. Lanca IOException se a conexao cair. */
    public String receive() throws IOException {
        return in.readLine();
    }

    public boolean isOpen() {
        return socket.isConnected() && !socket.isClosed();
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}