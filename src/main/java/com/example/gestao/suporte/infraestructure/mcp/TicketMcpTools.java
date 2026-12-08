package com.example.gestao.suporte.infraestructure.mcp;

import java.util.List;
import java.util.UUID;

import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.in.CreateTicketUseCase;
import com.example.gestao.suporte.domain.port.in.GetTicketUseCase;
import com.example.gestao.suporte.domain.port.in.TriageTicketUseCase;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class TicketMcpTools {

    private final CreateTicketUseCase createTicketUseCase;
    private final GetTicketUseCase getTicketUseCase;
    private final TriageTicketUseCase triageTicketUseCase;

    public TicketMcpTools(
            CreateTicketUseCase createTicketUseCase,
            GetTicketUseCase getTicketUseCase,
            TriageTicketUseCase triageTicketUseCase
    ) {
        this.createTicketUseCase = createTicketUseCase;
        this.getTicketUseCase = getTicketUseCase;
        this.triageTicketUseCase = triageTicketUseCase;
    }

    @Tool(description = "Creates a new support ticket in the system.")
    public TicketSummary createSupportTicket(
            @ToolParam(description = "Short ticket title") String title,
            @ToolParam(description = "Detailed problem description") String description
    ) {
        Ticket created = createTicketUseCase.createTicket(title, description);
        return TicketSummary.from(created);
    }

    @Tool(description = "Lists all support tickets currently stored.")
    public List<TicketSummary> listSupportTickets() {
        return getTicketUseCase.listAll().stream().map(TicketSummary::from).toList();
    }

    @Tool(description = "Runs the AI triage agent on an existing ticket ID.")
    public TicketSummary runTicketTriage(
            @ToolParam(description = "UUID of the ticket to triage") UUID ticketId
    ) {
        Ticket triaged = triageTicketUseCase.triageWithAgent(ticketId);
        return TicketSummary.from(triaged);
    }

    public record TicketSummary(
            UUID id,
            String title,
            String status,
            String priority,
            String aiSummary
    ) {
        static TicketSummary from(Ticket t) {
            return new TicketSummary(t.getId(), t.getTitle(), t.getStatus().name(), t.getPriority().name(), t.getAiSummary());
        }
    }
}
