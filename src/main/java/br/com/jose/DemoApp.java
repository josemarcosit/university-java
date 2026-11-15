package br.com.jose;

import br.com.jose.persistence.repositories.memory.*;
import br.com.jose.services.*;
import br.com.jose.shared.model.*;

import java.time.LocalDateTime;
import java.util.List;

public class DemoApp {

    public static void main(String[] args) {

        var userRepo = new InMemoryUserRepository();
        var labRepo = new InMemoryLaboratoryRepository();
        var computerRepo = new InMemoryComputerRepository();
        var reservationRepo = new InMemoryReservationRepository();

        var userService = new UserService(userRepo);
        var labService = new LaboratoryService(labRepo);
        var computerService = new ComputerService(computerRepo, labRepo);
        var reservationService = new ReservationService(reservationRepo, userRepo, computerRepo);

        // Cenário
        Student ana = userService.registerStudent("Ana Souza", "ana.souza", "senha123", "2024001");
        userService.registerAdministrator("Prof. Carlos", "carlos.admin", "admin456", "DCOMP");

        Laboratory lab = labService.createLaboratory("Lab de Programação", "B", "201");
        Computer pc1 = computerService.addComputer(lab.getId(), "LAB01-PC01");
        computerService.addComputer(lab.getId(), "LAB01-PC02");

        System.out.println(lab);
        System.out.println("Disponíveis: " + computerService.listAvailable(lab.getId()));

        LocalDateTime currentDateTime = LocalDateTime.now();
        Reservation r1 = reservationService.createReservation(
                ana.getId(), pc1.getId(), currentDateTime.plusHours(1), currentDateTime.plusHours(3));
        System.out.println("Reserva criada: " + r1);

        // Tentativa de reserva sobreposta — deve FALHAR
        try {
            reservationService.createReservation(
                    ana.getId(), pc1.getId(), currentDateTime.plusHours(2), currentDateTime.plusHours(4));
        } catch (Exception e) {
            System.out.println("Rejeitada (esperado): " + e.getMessage());
        }

        User logged  = userService.login("ana.souza", "senha123");
        System.out.println("Login ok: " + logged);
    }
}