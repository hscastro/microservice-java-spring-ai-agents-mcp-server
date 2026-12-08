package com.example.gestao.suporte.infraestructure.ai.tools;

import java.util.UUID;

import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.in.GetTicketUseCase;
import com.example.gestao.suporte.domain.port.in.TriageTicketUseCase;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;


@Component
public class TicketAgentTools {

    private final GetTicketUseCase getTicketUseCase;
    private final TriageTicketUseCase triageTicketUseCase;

    public TicketAgentTools(GetTicketUseCase getTicketUseCase, TriageTicketUseCase triageTicketUseCase) {
        this.getTicketUseCase = getTicketUseCase;
        this.triageTicketUseCase = triageTicketUseCase;
    }

    @Tool(description = "Fetches full details of a support ticket by its UUID.")
    public TicketDetails getTicketDetails(
            @ToolParam(description = "UUID of the support ticket") UUID ticketId
    ) {
        Ticket t = getTicketUseCase.getById(ticketId);
        return new TicketDetails(
                t.getId(),
                t.getTitle(),
                t.getDescription(),
                t.getStatus().name(),
                t.getPriority().name()
        );
    }

    @Tool(description = "Saves the triage decision (priority and concise summary) for a ticket.")
    public String saveTicketTriage(
            @ToolParam(description = "UUID of the support ticket") UUID ticketId,
            @ToolParam(description = "Priority: LOW, MEDIUM, HIGH, or CRITICAL") Ticket.Priority priority,
            @ToolParam(description = "Concise 1-2 sentence technical summary in Portuguese") String summary
    ) {
        Ticket updated = triageTicketUseCase.applyTriageDecision(ticketId, priority, summary);
        return "Triaged ticket " + updated.getId() + " with priority " + updated.getPriority();
    }

    public record TicketDetails(
            UUID id,
            String title,
            String description,
            String status,
            String currentPriority
    ) {}
}