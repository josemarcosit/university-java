package br.com.jose.services;

import br.com.jose.persistence.repositories.*;
import br.com.jose.shared.exception.DomainException;
import br.com.jose.shared.model.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Mockito: substituimos os repositorios por "bochechas" controladas.
 * Objetivo: testar o SERVICO isoladamente — quais metodos ele chama,
 * como reage a cada cenario do repositorio — sem banco, sem rede.
 */
@ExtendWith(MockitoExtension.class)
class ReservationServiceMockitoTest {

    @Mock UserRepository userRepository;             // cria os mocks
    @Mock ComputerRepository computerRepository;
    @Mock ReservationRepository reservationRepository;

    @InjectMocks ReservationService service;         // injeta os mocks no construtor do service

    Student ana;
    Computer pc1;
    LocalDateTime start;

    @BeforeEach
    void setUp() {
        ana = new Student("Ana", "ana", "senha123", "2024001");
        pc1 = new Computer("PC-01");
        start = LocalDateTime.now().plusHours(1);
    }

    @Test
    @DisplayName("Conflito reportado pelo repositorio vira DomainException com mensagem de negocio")
    void conflitoDoRepositorioViraExcecaoDeNegocio() {
        when(userRepository.findById(ana.getId())).thenReturn(Optional.of(ana));
        when(computerRepository.findById(pc1.getId())).thenReturn(Optional.of(pc1));
        when(reservationRepository.findActiveByComputer(pc1.getId())).thenReturn(java.util.List.of());
        // repositorio (que e a fonte da verdade atomica) diz: HA CONFLITO
        when(reservationRepository.createIfNoConflict(any(), any(), any(), any()))
                .thenReturn(Optional.empty());

        DomainException ex = assertThrows(DomainException.class,
                () -> service.createReservation(ana.getId(), pc1.getId(), start, start.plusHours(2)));
        assertTrue(ex.getMessage().contains("Conflito"));

        verify(reservationRepository).findActiveByComputer(pc1.getId());
        verify(reservationRepository, times(1)).createIfNoConflict(eq(ana), eq(pc1), any(), any());
        verifyNoMoreInteractions(reservationRepository); // nunca gravou nada além da tentativa
    }

    @Test
    @DisplayName("Computador inexistente: NUNCA chega a tocar no repositorio de reservas")
    void computadorInexistenteNaoTocaRepositorioDeReservas() {
        when(userRepository.findById(ana.getId())).thenReturn(Optional.of(ana));
        when(computerRepository.findById(pc1.getId())).thenReturn(Optional.empty());

        assertThrows(DomainException.class,
                () -> service.createReservation(ana.getId(), pc1.getId(), start, start.plusHours(1)));

        verifyNoInteractions(reservationRepository); // curto-circuito verificado!
    }
}