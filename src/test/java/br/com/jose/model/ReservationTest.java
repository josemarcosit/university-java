package br.com.jose.model;

import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.Computer;
import br.com.jose.shared.model.Reservation;
import br.com.jose.shared.model.Student;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ReservationTest {

    private Student aluno() {
        return new Student("Ana Souza", "ana", "senha123", "2024001");
    }

    @Test
    void intervalosSobrepostosDevemSerDetectados() {
        Computer pc = new Computer("PC-01");
        LocalDateTime base = LocalDateTime.of(2026, 11, 11, 14, 0);
        Reservation r = new Reservation(aluno(), pc, base, base.plusHours(2));

        // caso 1: começa dentro do intervalo
        assertTrue(r.overlaps(base.plusHours(1), base.plusHours(3)));
        // caso 2: engloba o intervalo
        assertTrue(r.overlaps(base.minusHours(1), base.plusHours(4)));
        // caso 3: termina dentro do intervalo
        assertTrue(r.overlaps(base.minusHours(1), base.plusMinutes(30)));
        // caso 4: sem sobreposição (encosta exatamente no fim — NÃO é sobreposição)
        assertFalse(r.overlaps(base.plusHours(2), base.plusHours(4)));
        assertFalse(r.overlaps(base.minusHours(2), base));
    }

    @Test
    void fimDeveSerDepoisDoInicio() {
        Computer pc = new Computer("PC-01");
        LocalDateTime base = LocalDateTime.now();

        assertThrows(IllegalArgumentException.class,
                () -> new Reservation(aluno(), pc, base, base));       // início == fim
        assertThrows(IllegalArgumentException.class,
                () -> new Reservation(aluno(), pc, base, base.minusHours(1))); // fim antes
    }

    @Test
    void soReservaAtivaPodeSerCancelada() {
        Computer pc = new Computer("PC-01");
        LocalDateTime base = LocalDateTime.now();
        Reservation r = new Reservation(aluno(), pc, base, base.plusHours(1));

        r.cancel();
        assertThrows(DomainException.class, r::cancel); // cancelar duas vezes falha
    }
}