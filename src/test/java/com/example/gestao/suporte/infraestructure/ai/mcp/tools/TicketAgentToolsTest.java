package com.example.gestao.suporte.infraestructure.ai.mcp.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.in.GetTicketUseCase;
import com.example.gestao.suporte.domain.port.in.TriageTicketUseCase;
import com.example.gestao.suporte.domain.port.out.KnowledgeBasePort;
import com.example.gestao.suporte.infraestructure.ai.tools.TicketAgentTools;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TicketAgentToolsTest {

    private static final UUID REPORTER_ID =
            UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Mock
    private GetTicketUseCase getTicketUseCase;

    @Mock
    private TriageTicketUseCase triageTicketUseCase;

    @Mock
    private KnowledgeBasePort knowledgeBasePort;

    private TicketAgentTools tools;

    @BeforeEach
    void setUp() {
        tools = new TicketAgentTools(getTicketUseCase, triageTicketUseCase, knowledgeBasePort);
    }

    @Test
    void shouldFetchTicketDetails() {
        Ticket ticket = Ticket.create("Erro login", "HTTP 502", REPORTER_ID);
        when(getTicketUseCase.getById(ticket.getId())).thenReturn(ticket);

        TicketAgentTools.TicketDetails details = tools.getTicketDetails(ticket.getId());

        assertThat(details.id()).isEqualTo(ticket.getId());
        assertThat(details.title()).isEqualTo("Erro login");
        assertThat(details.description()).isEqualTo("HTTP 502");
        assertThat(details.status()).isEqualTo("OPEN");
        assertThat(details.currentPriority()).isEqualTo("MEDIUM");
    }

    @Test
    void shouldSearchRunbooksViaKnowledgePort() {
        var snippets = List.of(new KnowledgeBasePort.KnowledgeSnippet("runbook-sso.md", "Classificar como HIGH"));
        when(knowledgeBasePort.searchRelevantRunbooks("SSO 502", 3)).thenReturn(snippets);

        var result = tools.searchRunbooks("SSO 502");

        assertThat(result).containsExactlyElementsOf(snippets);
    }

    @Test
    void shouldSaveTicketTriageAndReturnConfirmationMessage() {
        Ticket ticket = Ticket.create("Erro login", "HTTP 502", REPORTER_ID);
        ticket.applyTriage(Ticket.Priority.HIGH, "Resumo técnico");
        when(triageTicketUseCase.applyTriageDecision(ticket.getId(), Ticket.Priority.HIGH, "Resumo técnico"))
                .thenReturn(ticket);

        String response = tools.saveTicketTriage(ticket.getId(), Ticket.Priority.HIGH, "Resumo técnico");

        assertThat(response).contains(ticket.getId().toString()).contains("HIGH");
    }
}
