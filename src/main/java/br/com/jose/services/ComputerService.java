package br.com.jose.services;

import br.com.jose.persistence.repositories.ComputerRepository;
import br.com.jose.persistence.repositories.LaboratoryRepository;
import br.com.jose.shared.enums.ComputerStatus;
import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.Computer;
import br.com.jose.shared.model.Laboratory;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class ComputerService {

    private final ComputerRepository computerRepository;
    private final LaboratoryRepository laboratoryRepository;

    public ComputerService(ComputerRepository computerRepository,
                           LaboratoryRepository laboratoryRepository) {
        this.computerRepository = computerRepository;
        this.laboratoryRepository = laboratoryRepository;
    }

    public Computer addComputer(UUID laboratoryId, String tag) {
        Laboratory lab = laboratoryRepository.findById(laboratoryId)
                .orElseThrow(() -> new DomainException("Laboratório não encontrado: " + laboratoryId));

        // RN: a tag deve ser única dentro do laboratório
        boolean tagExists = computerRepository.findByLaboratoryId(lab.getId()).stream()
                .anyMatch(c -> c.getTag().equalsIgnoreCase(tag));
        if (tagExists) {
            throw new DomainException("Já existe um computador com a tag " + tag + " neste laboratório.");
        }

        Computer computer = new Computer(tag);
        lab.addComputer(computer);
        return computerRepository.save(computer, lab.getId());
    }

    public void changeStatus(UUID computerId, ComputerStatus newStatus) {
        Computer computer = computerRepository.findById(computerId)
                .orElseThrow(() -> new DomainException("Computador não encontrado: " + computerId));
        computer.changeStatus(newStatus);
        computerRepository.updateStatus(computerId, newStatus);
    }

    public List<Computer> listAvailable(UUID laboratoryId) {
        Laboratory lab = laboratoryRepository.findById(laboratoryId)
                .orElseThrow(() -> new DomainException("Laboratório não encontrado: " + laboratoryId));
        return computerRepository.findByLaboratoryId(lab.getId()).stream()
                .filter(Computer::isAvailable)
                .toList();
    }

    public Optional<Computer> findByTag(UUID laboratoryId, String tag) {
        Laboratory lab = laboratoryRepository.findById(laboratoryId)
                .orElseThrow(() -> new DomainException("Laboratório não encontrado: " + laboratoryId));
        return computerRepository.findByLaboratoryId(lab.getId()).stream()
                .filter(computer -> computer.getTag().equalsIgnoreCase(tag))
                .findFirst();
    }
}
