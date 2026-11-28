package br.com.jose.persistence;

import br.com.jose.persistence.repositories.*;
import br.com.jose.persistence.repositories.jdbc.*;
import br.com.jose.persistence.repositories.memory.*;

/** DIP na pratica: o Server escolhe a implementacao por argumento. */
public final class RepositoryFactory {

    public record Repositories(UserRepository users, LaboratoryRepository labs,
                               ComputerRepository computers, ReservationRepository reservations) { }

    public static Repositories memory() {
        return new Repositories(new InMemoryUserRepository(), new InMemoryLaboratoryRepository(),
                new InMemoryComputerRepository(), new InMemoryReservationRepository());
    }

    public static Repositories sqlite(String file) {
        Database.init("jdbc:sqlite:" + file);
        return new Repositories(new JdbcUserRepository(), new JdbcLaboratoryRepository(),
                new JdbcComputerRepository(), new JdbcReservationRepository());
    }

    private RepositoryFactory() { }
}