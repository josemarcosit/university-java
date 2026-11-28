package br.com.jose.shared.protocol;

/**
 * Constantes do protocolo texto v1.
 * Compartilhado entre cliente e servidor — nunca duplique esses valores.
 */
public final class Protocol {

    private Protocol() { }

    public static final int DEFAULT_PORT = 5001;

    public static final String OK = "OK";
    public static final String ERROR = "ERROR";

    // Códigos de erro
    public static final String BAD_REQUEST = "BAD_REQUEST";
    public static final String UNAUTHORIZED = "UNAUTHORIZED";
    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String UNAVAILABLE = "UNAVAILABLE";
    public static final String CONFLICT = "CONFLICT";
    public static final String INTERNAL = "INTERNAL";

    // Delimitadores
    public static final String FIELD = ";";
    public static final String RECORD = "|";

    // Comandos
    public static final String CMD_LOGIN = "LOGIN";
    public static final String CMD_LIST_LABS = "LIST_LABS";
    public static final String CMD_LIST_AVAILABLE = "LIST_AVAILABLE";
    public static final String CMD_RESERVE = "RESERVE";
    public static final String CMD_MY_RESERVATIONS = "MY_RESERVATIONS";
    public static final String CMD_SET_STATUS = "SET_STATUS";
    public static final String CMD_BYE = "BYE";
}