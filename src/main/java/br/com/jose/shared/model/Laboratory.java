package br.com.jose.shared.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * COMPOSIÇÃO: o laboratório é dono dos seus computadores.
 * Ninguém manipula o mapa interno diretamente — só via métodos do lab.
 */
public class Laboratory {

    private final UUID id;
    private String name;
    private String building;
    private String room;
    private final Map<UUID, Computer> computers = new LinkedHashMap<>();

    public Laboratory(String name, String building, String room) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Nome do laboratório é obrigatório.");
        }
        this.id = UUID.randomUUID();
        this.name = name;
        this.building = building;
        this.room = room;
    }

    /** Reidratação com id vindo do banco (computadores são carregados à parte). */
    public Laboratory(UUID id, String name, String building, String room) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Nome do laboratório é obrigatório.");
        this.id = id; this.name = name; this.building = building; this.room = room;
    }

    public void addComputer(Computer computer) {
        computers.put(computer.getId(), computer);
    }

    public boolean removeComputer(UUID computerId) {
        return computers.remove(computerId) != null;
    }

    public Optional<Computer> findComputer(UUID computerId) {
        return Optional.ofNullable(computers.get(computerId));
    }

    public List<Computer> listComputers() {
        return List.copyOf(computers.values()); // cópia defensiva: ninguém altera por fora
    }

    public List<Computer> availableComputers() {
        List<Computer> available = new ArrayList<>();
        for (Computer c : computers.values()) {
            if (c.isAvailable()) {
                available.add(c);
            }
        }
        return available;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getBuilding() { return building; }
    public String getRoom() { return room; }

    @Override
    public String toString() {
        return "%s (prédio %s, sala %s) — %d computadores".formatted(
                name, building, room, computers.size());
    }
}