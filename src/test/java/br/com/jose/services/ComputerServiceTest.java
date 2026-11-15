package br.com.jose.services;

import br.com.jose.persistence.repositories.memory.InMemoryComputerRepository;
import br.com.jose.persistence.repositories.memory.InMemoryLaboratoryRepository;
import br.com.jose.shared.enums.ComputerStatus;
import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.Computer;
import br.com.jose.shared.model.Laboratory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ComputerServiceTest {

    private ComputerService computerService;
    private Laboratory lab;

    @BeforeEach
    void setUp() {
        var labRepo = new InMemoryLaboratoryRepository();
        computerService = new ComputerService(new InMemoryComputerRepository(), labRepo);
        lab = new Laboratory("Lab 1", "B", "201");
        labRepo.save(lab);
    }

    @Test
    @DisplayName("Computador nasce disponível e aparece na lista de disponíveis")
    void computadorNovoEstaDisponivel() {
        Computer pc = computerService.addComputer(lab.getId(), "PC-01");

        List<Computer> disponiveis = computerService.listAvailable(lab.getId());

        assertEquals(1, disponiveis.size());
        assertEquals(pc.getId(), disponiveis.get(0).getId());
    }

    @Test
    @DisplayName("Computador em manutenção sai da lista de disponíveis")
    void manutencaoRemoveDaLista() {
        Computer pc = computerService.addComputer(lab.getId(), "PC-01");

        computerService.changeStatus(pc.getId(), ComputerStatus.MAINTENANCE);

        assertTrue(computerService.listAvailable(lab.getId()).isEmpty());
    }

    @Test
    @DisplayName("Deve impedir tag duplicada no mesmo laboratório")
    void deveImpedirTagDuplicada() {
        computerService.addComputer(lab.getId(), "PC-01");

        assertThrows(DomainException.class, () -> computerService.addComputer(lab.getId(), "pc-01"));
    }

    @Test
    @DisplayName("Deve rejeitar computador em laboratório inexistente")
    void deveRejeitarLaboratorioInexistente() {
        assertThrows(DomainException.class,
                () -> computerService.addComputer(java.util.UUID.randomUUID(), "PC-99"));
    }
}