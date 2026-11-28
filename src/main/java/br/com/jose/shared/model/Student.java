package br.com.jose.shared.model;

import br.com.jose.shared.enums.Role;

import java.util.UUID;

public class Student extends User {

    private final String registrationNumber;

    public Student(String fullName, String username, String rawPassword, String registrationNumber) {
        super(fullName, username, rawPassword, Role.STUDENT);
        if (registrationNumber == null || registrationNumber.isBlank()) {
            throw new IllegalArgumentException("Número de matrícula é obrigatório.");
        }
        this.registrationNumber = registrationNumber;
    }

    /** Reidratação (banco -> objeto). Veja User(..., preHashed). */
    public Student(String fullName, String username, String passwordHash,
                String registrationNumber, boolean preHashed) {
        super(fullName, username, passwordHash, Role.STUDENT, preHashed);
        validateRegistrationNumber(registrationNumber);
        this.registrationNumber = registrationNumber;
    }

    public Student(UUID id, String fullName, String username, String passwordHash,
                   String registrationNumber, boolean preHashed) {
        super(id, fullName, username, passwordHash, Role.STUDENT, preHashed);
        validateRegistrationNumber(registrationNumber);
        this.registrationNumber = registrationNumber;
    }

    private static void validateRegistrationNumber(String registrationNumber) {
        if (registrationNumber == null || registrationNumber.isBlank()) {
            throw new IllegalArgumentException("Número de matrícula é obrigatório.");
        }
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    @Override
    public String toString() {
        return "Aluno: " + super.toString() + " | matrícula: " + registrationNumber;
    }
}