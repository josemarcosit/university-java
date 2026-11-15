package br.com.jose.services;

import br.com.jose.persistence.repositories.UserRepository;
import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.Administrator;
import br.com.jose.shared.model.Student;
import br.com.jose.shared.model.User;

public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Student registerStudent(String fullName, String username, String rawPassword, String registrationNumber) {
        ensureUsernameIsFree(username);
        return (Student) userRepository.save(
                new Student(fullName, username, rawPassword, registrationNumber));
    }

    public Administrator registerAdministrator(String fullName, String username, String rawPassword, String department) {
        ensureUsernameIsFree(username);
        return (Administrator) userRepository.save(
                new Administrator(fullName, username, rawPassword, department));
    }

    public User login(String username, String rawPassword) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new DomainException("Usuário ou senha inválidos."));
        if (!user.checkPassword(rawPassword)) {
            throw new DomainException("Usuário ou senha inválidos.");
        }
        return user;
    }

    private void ensureUsernameIsFree(String username) {
        if (userRepository.findByUsername(username).isPresent()) {
            throw new DomainException("Username já está em uso: " + username);
        }
    }
}
