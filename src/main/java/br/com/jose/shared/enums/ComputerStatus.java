package br.com.jose.shared.enums;

public enum ComputerStatus {
    AVAILABLE("Disponível"),
    IN_USE("Em uso"),
    MAINTENANCE("Em manutenção");

    private final String label;

    ComputerStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}