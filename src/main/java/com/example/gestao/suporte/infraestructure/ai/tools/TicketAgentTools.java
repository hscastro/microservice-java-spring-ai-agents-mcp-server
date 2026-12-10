package com.example.gestao.suporte.infraestructure.ai.tools;

import java.util.List;
import java.util.UUID;

import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.in.GetTicketUseCase;
import com.example.gestao.suporte.domain.port.in.TriageTicketUseCase;
import com.example.gestao.suporte.domain.port.out.KnowledgeBasePort;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import static com.example.gestao.suporte.domain.port.out.KnowledgeBasePort.*;


@Component
public class TicketAgentTools {

    private final GetTicketUseCase getTicketUseCase;
    private final TriageTicketUseCase triageTicketUseCase;
    private final KnowledgeBasePort knowledgeBasePort;

    public TicketAgentTools(GetTicketUseCase getTicketUseCase, TriageTicketUseCase triageTicketUseCase, KnowledgeBasePort knowledgeBasePort) {
        this.getTicketUseCase = getTicketUseCase;
        this.triageTicketUseCase = triageTicketUseCase;
        this.knowledgeBasePort = knowledgeBasePort;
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

    @Tool(description = "Searches internal runbooks and SLA policies relevant to a ticket problem.")
    public List<KnowledgeSnippet> searchRunbooks(
            @ToolParam(description = "Technical symptoms or affected service to search for") String query
    ) {
        return knowledgeBasePort.searchRelevantRunbooks(query, 3);
    }

    public record TicketDetails(
            UUID id,
            String title,
            String description,
            String status,
            String currentPriority
    ) {}
}