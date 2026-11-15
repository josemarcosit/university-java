package br.com.jose.shared.exception;

/**
 * Representa uma violação de REGRA DE NEGÓCIO.
 * Diferente de IllegalArgumentException (dado malformado),
 * DomainException significa: "o dado é válido, mas a operação não é permitida".
 */
public class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }
}