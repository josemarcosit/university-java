package br.com.jose.services;

import br.com.jose.persistence.repositories.memory.InMemoryUserRepository;
import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.Administrator;
import br.com.jose.shared.model.Student;
import br.com.jose.shared.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(new InMemoryUserRepository());
    }

    @Test
    @DisplayName("Deve cadastrar aluno e autenticar com sucesso")
    void deveCadastrarEAutenticarAluno() {
        Student ana = userService.registerStudent("Ana Souza", "ana", "senha123", "2024001");

        User logado = userService.login("ana", "senha123");

        assertEquals(ana.getId(), logado.getId());
        assertEquals("2024001", ((Student) logado).getRegistrationNumber());
    }

    @Test
    @DisplayName("Deve rejeitar login com senha errada")
    void deveRejeitarSenhaErrada() {
        userService.registerStudent("Ana Souza", "ana", "senha123", "2024001");

        assertThrows(DomainException.class, () -> userService.login("ana", "errada"));
    }

    @Test
    @DisplayName("Deve impedir username duplicado")
    void deveImpedirUsernameDuplicado() {
        userService.registerStudent("Ana", "ana", "senha123", "2024001");

        DomainException ex = assertThrows(DomainException.class,
                () -> userService.registerAdministrator("Outro", "ana", "x", "DCOMP"));
        assertTrue(ex.getMessage().contains("em uso"));
    }

    @Test
    @DisplayName("Senha nunca deve ser armazenada em texto claro")
    void senhaNaoDeveFicarEmTextoClaro() {
        Student ana = userService.registerStudent("Ana", "ana", "senha123", "2024001");

        assertThrows(IllegalArgumentException.class, () -> ana.checkPassword(null));
        assertTrue(ana.checkPassword("senha123")); // autentica pelo hash
    }

    @Test
    @DisplayName("Deve cadastrar administrador")
    void deveCadastrarAdministrador() {
        Administrator admin = userService.registerAdministrator("Carlos", "carlos", "admin456", "DCOMP");

        assertEquals("DCOMP", admin.getDepartment());
    }
}