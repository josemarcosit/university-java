package br.com.jose.shared.model;

import br.com.jose.shared.enums.Role;

public class Student extends User {

    private final String registrationNumber;

    public Student(String fullName, String username, String rawPassword, String registrationNumber) {
        super(fullName, username, rawPassword, Role.STUDENT);
        if (registrationNumber == null || registrationNumber.isBlank()) {
            throw new IllegalArgumentException("Número de matrícula é obrigatório.");
        }
        this.registrationNumber = registrationNumber;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    @Override
    public String toString() {
        return "Aluno: " + super.toString() + " | matrícula: " + registrationNumber;
    }
}