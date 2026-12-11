package com.example.gestao.suporte.infraestructure.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.in.CreateTicketUseCase;
import com.example.gestao.suporte.domain.port.in.GetTicketUseCase;
import com.example.gestao.suporte.domain.port.in.TriageTicketUseCase;
import com.example.gestao.suporte.domain.port.in.UpdateTicketUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TicketMcpToolsTest {

    @Mock
    private CreateTicketUseCase createTicketUseCase;

    @Mock
    private GetTicketUseCase getTicketUseCase;

    @Mock
    private TriageTicketUseCase triageTicketUseCase;

    @Mock
    private UpdateTicketUseCase updateTicketUseCase;

    private TicketMcpTools mcpTools;

    @BeforeEach
    void setUp() {
        mcpTools = new TicketMcpTools(
                createTicketUseCase,
                getTicketUseCase,
                triageTicketUseCase,
                updateTicketUseCase
        );
    }

    @Test
    void shouldCreateSupportTicket() {
        Ticket ticket = Ticket.create("Erro checkout", "HTTP 500");
        when(createTicketUseCase.createTicket("Erro checkout", "HTTP 500")).thenReturn(ticket);

        TicketMcpTools.TicketSummary summary = mcpTools.createSupportTicket("Erro checkout", "HTTP 500");

        assertThat(summary.id()).isEqualTo(ticket.getId());
        assertThat(summary.title()).isEqualTo("Erro checkout");
        assertThat(summary.status()).isEqualTo("OPEN");
        assertThat(summary.priority()).isEqualTo("MEDIUM");
    }

    @Test
    void shouldListSupportTickets() {
        Ticket ticket = Ticket.create("Bug", "Detalhes");
        when(getTicketUseCase.listAll()).thenReturn(List.of(ticket));

        List<TicketMcpTools.TicketSummary> results = mcpTools.listSupportTickets();

        assertThat(results).hasSize(1);
        assertThat(results.get(0).id()).isEqualTo(ticket.getId());
    }

    @Test
    void shouldRunTicketTriage() {
        Ticket ticket = Ticket.create("Bug", "Detalhes");
        ticket.applyTriage(Ticket.Priority.HIGH, "Resumo IA");
        when(triageTicketUseCase.triageWithAgent(ticket.getId())).thenReturn(ticket);

        TicketMcpTools.TicketSummary summary = mcpTools.runTicketTriage(ticket.getId());

        assertThat(summary.status()).isEqualTo("TRIAGED");
        assertThat(summary.priority()).isEqualTo("HIGH");
        assertThat(summary.aiSummary()).isEqualTo("Resumo IA");
    }

    @Test
    void shouldUpdateSupportTicket() {
        Ticket ticket = Ticket.create("Título inicial", "Descrição inicial");
        ticket.updateDetails("Título atualizado", "Descrição atualizada");
        UUID id = ticket.getId();
        when(updateTicketUseCase.updateTicket(id, "Título atualizado", "Descrição atualizada"))
                .thenReturn(ticket);

        TicketMcpTools.TicketSummary summary = mcpTools.updateSupportTicket(
                id,
                "Título atualizado",
                "Descrição atualizada"
        );

        assertThat(summary.id()).isEqualTo(id);
        assertThat(summary.title()).isEqualTo("Título atualizado");
    }
}
