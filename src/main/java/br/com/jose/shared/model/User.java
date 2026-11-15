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
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Nome completo é obrigatório.");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username é obrigatório.");
        }
        Objects.requireNonNull(role, "Papel (role) não pode ser nulo.");

        this.id = UUID.randomUUID();
        this.fullName = fullName;
        this.username = username;
        this.passwordHash = PasswordUtils.hash(rawPassword);
        this.role = role;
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

    @Override
    public String toString() {
        return "%s [%s] (%s)".formatted(fullName, username, role.getLabel());
    }
}