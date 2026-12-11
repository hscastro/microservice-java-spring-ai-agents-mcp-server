package com.example.gestao.suporte.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.example.gestao.suporte.application.service.TicketApplicationService;
import com.example.gestao.suporte.domain.exception.TicketNotFoundException;
import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.out.TicketRepositoryPort;
import com.example.gestao.suporte.infraestructure.ai.agents.SupportTriageAgent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


@ExtendWith(MockitoExtension.class)
class TicketApplicationServiceTest {

    @Mock
    private TicketRepositoryPort ticketRepository;

    @Mock
    private SupportTriageAgent triageAgent;

    private TicketApplicationService service;

    @BeforeEach
    void setUp() {
        service = new TicketApplicationService(ticketRepository, triageAgent);
    }

    @Test
    void shouldCreateAndPersistTicket() {
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket created = service.createTicket("Erro API", "Timeout no gateway");

        assertThat(created.getTitle()).isEqualTo("Erro API");
        assertThat(created.getStatus()).isEqualTo(Ticket.Status.OPEN);
        verify(ticketRepository).save(any(Ticket.class));
    }

    @Test
    void shouldReturnTicketWhenFoundById() {
        Ticket ticket = Ticket.create("Título", "Descrição");
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        Ticket result = service.getById(ticket.getId());

        assertThat(result).isEqualTo(ticket);
    }

    @Test
    void shouldThrowTicketNotFoundExceptionWhenIdDoesNotExist() {
        UUID missingId = UUID.randomUUID();
        when(ticketRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(missingId))
                .isInstanceOf(TicketNotFoundException.class)
                .hasMessageContaining(missingId.toString());
    }

    @Test
    void shouldListAllTickets() {
        List<Ticket> tickets = List.of(
                Ticket.create("Ticket 1", "Desc 1"),
                Ticket.create("Ticket 2", "Desc 2")
        );
        when(ticketRepository.findAll()).thenReturn(tickets);

        assertThat(service.listAll()).hasSize(2);
    }

    @Test
    void shouldTriggerAgentAndReturnUpdatedTicketOnTriage() {
        Ticket initial = Ticket.create("Checkout fora", "Erro 500");
        Ticket triaged = Ticket.restore(
                initial.getId(),
                initial.getTitle(),
                initial.getDescription(),
                Ticket.Status.TRIAGED,
                Ticket.Priority.CRITICAL,
                "Incidente crítico no checkout.",
                initial.getCreatedAt(),
                initial.getUpdatedAt()
        );

        when(ticketRepository.findById(initial.getId()))
                .thenReturn(Optional.of(initial))
                .thenReturn(Optional.of(triaged));

        Ticket result = service.triageWithAgent(initial.getId());

        verify(triageAgent).triageTicket(initial.getId());
        assertThat(result.getStatus()).isEqualTo(Ticket.Status.TRIAGED);
        assertThat(result.getPriority()).isEqualTo(Ticket.Priority.CRITICAL);
    }

    @Test
    void shouldNotCallAgentWhenTicketDoesNotExist() {
        UUID missingId = UUID.randomUUID();
        when(ticketRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.triageWithAgent(missingId))
                .isInstanceOf(TicketNotFoundException.class);

        verify(triageAgent, never()).triageTicket(any());
    }

    @Test
    void shouldApplyTriageDecisionAndSave() {
        Ticket ticket = Ticket.create("Lentidão", "Consulta demorando 8s");
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket updated = service.applyTriageDecision(
                ticket.getId(),
                Ticket.Priority.HIGH,
                "Degradação severa de latência."
        );

        assertThat(updated.getStatus()).isEqualTo(Ticket.Status.TRIAGED);
        assertThat(updated.getPriority()).isEqualTo(Ticket.Priority.HIGH);
        assertThat(updated.getAiSummary()).isEqualTo("Degradação severa de latência.");
        verify(ticketRepository).save(ticket);
    }

    @Test
    void shouldUpdateTicketDetailsAndSave() {
        Ticket ticket = Ticket.create("Título antigo", "Descrição antiga");
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket updated = service.updateTicket(ticket.getId(), "Título atualizado", "Descrição atualizada");

        assertThat(updated.getTitle()).isEqualTo("Título atualizado");
        assertThat(updated.getDescription()).isEqualTo("Descrição atualizada");
        verify(ticketRepository).save(ticket);
    }

    @Test
    void shouldThrowTicketNotFoundExceptionWhenUpdatingMissingTicket() {
        UUID missingId = UUID.randomUUID();
        when(ticketRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateTicket(missingId, "Novo título", "Nova descrição"))
                .isInstanceOf(TicketNotFoundException.class)
                .hasMessageContaining(missingId.toString());

        verify(ticketRepository, never()).save(any());
    }
}
