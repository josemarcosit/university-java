package br.com.jose.shared.enums;

public enum Role {
    STUDENT("Aluno"),
    ADMIN("Administrador");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}