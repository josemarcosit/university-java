package br.com.jose.shared.enums;

public enum ReservationStatus {
    ACTIVE("Ativa"),
    CANCELLED("Cancelada"),
    COMPLETED("Concluída");

    private final String label;

    ReservationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}