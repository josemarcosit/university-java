package br.com.jose.shared.model;

import br.com.jose.shared.enums.Role;
import br.com.jose.shared.util.PasswordUtils;

import java.util.Objects;
import java.util.UUID;

/**
 * Entidade abstrata: representa QUALQUER usuário do sistema.
 * Não pode ser instanciada diretamente — apenas via subclasses.
 */
public abstract class User {

    private final UUID id;
    private String fullName;
    private final String username;
    private String passwordHash;
    private final Role role;

    protected User(String fullName, String username, String rawPassword, Role role) {
        this(UUID.randomUUID(), fullName, username, rawPassword, role, false);
    }

    protected User(UUID id, String fullName, String username, String password,
                   Role role, boolean preHashed) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Nome completo é obrigatório.");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username é obrigatório.");
        }
        Objects.requireNonNull(role, "Papel (role) não pode ser nulo.");

        this.id = Objects.requireNonNull(id, "ID do usuário não pode ser nulo.");
        this.fullName = fullName;
        this.username = username;
        this.passwordHash = preHashed ? password : PasswordUtils.hash(password);
        this.role = role;
    }

    /** Reidratação de persistência: passwordHash JÁ é hash (nao re-hashear). */
    protected User(String fullName, String username, String passwordHash,
                Role role, boolean preHashed) {
        this(UUID.randomUUID(), fullName, username, passwordHash, role, preHashed);
    }

    public UUID getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

    public boolean checkPassword(String rawPassword) {
        return PasswordUtils.matches(rawPassword, this.passwordHash);
    }

    /**
     * APENAS para camada de persistencia. Nunca exponha isso em protocolos
     * ou APIs publicas — e o hash da senha (ja e o maximo que deve vazar).
     */
    public String getPasswordHashForPersistence() {
        return passwordHash;
    }

    @Override
    public String toString() {
        return "%s [%s] (%s)".formatted(fullName, username, role.getLabel());
    }
}