package br.com.jose.services;

import br.com.jose.persistence.repositories.LaboratoryRepository;
import br.com.jose.shared.model.Laboratory;

import java.util.List;

public class LaboratoryService {

    private final LaboratoryRepository laboratoryRepository;

    public LaboratoryService(LaboratoryRepository laboratoryRepository) {
        this.laboratoryRepository = laboratoryRepository;
    }

    public Laboratory createLaboratory(String name, String building, String room) {
        return laboratoryRepository.save(new Laboratory(name, building, room));
    }

    public List<Laboratory> listAll() {
        return laboratoryRepository.findAll();
    }
}