package br.com.jose.shared.model;

import br.com.jose.shared.enums.Role;

public class Administrator extends User {

    private final String department;

    public Administrator(String fullName, String username, String rawPassword, String department) {
        super(fullName, username, rawPassword, Role.ADMIN);
        if (department == null || department.isBlank()) {
            throw new IllegalArgumentException("Departamento é obrigatório.");
        }
        this.department = department;
    }

    public String getDepartment() {
        return department;
    }

    @Override
    public String toString() {
        return "Admin: " + super.toString() + " | departamento: " + department;
    }
}