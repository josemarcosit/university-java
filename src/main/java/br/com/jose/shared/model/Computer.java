package br.com.jose.shared.model;

import br.com.jose.shared.enums.ComputerStatus;

import java.util.Objects;
import java.util.UUID;

public class Computer {

    private final UUID id;
    private final String tag;
    private ComputerStatus status;

    public Computer(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new IllegalArgumentException("Tag do computador é obrigatória.");
        }
        this.id = UUID.randomUUID();
        this.tag = tag;
        this.status = ComputerStatus.AVAILABLE;
    }

    /** Reidratação com id e status vindos do banco. */
    public Computer(UUID id, String tag, ComputerStatus status) {
        if (tag == null || tag.isBlank()) throw new IllegalArgumentException("Tag do computador é obrigatória.");
        this.id = id; this.tag = tag; this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public String getTag() {
        return tag;
    }

    public ComputerStatus getStatus() {
        return status;
    }

    public boolean isAvailable() {
        return status == ComputerStatus.AVAILABLE;
    }

    public void changeStatus(ComputerStatus newStatus) {
        this.status = Objects.requireNonNull(newStatus, "Status não pode ser nulo.");
    }

    @Override
    public String toString() {
        return "%s [%s]".formatted(tag, status.getLabel());
    }
}