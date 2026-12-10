package com.example.gestao.suporte.infraestructure.ai.agents;

import java.util.UUID;

import com.example.gestao.suporte.infraestructure.ai.tools.TicketAgentTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

@Component
public class SupportTriageAgent {

    private static final String SYSTEM_PROMPT = """
        You are an autonomous Support Triage Agent.
        Your job:
        1. Call `getTicketDetails` for the given ticket ID.
        2. Call `searchRunbooks` using the ticket symptoms/service to find internal SLA and escalation rules.
        3. Classify priority strictly following the retrieved runbooks (CRITICAL, HIGH, MEDIUM, or LOW).
        4. Write a concise summary in Portuguese (max 2 sentences) citing the applicable runbook/team if found.
        5. Call `saveTicketTriage` to persist the decision.
        """;

    private final ChatClient chatClient;

    public SupportTriageAgent(ChatClient.Builder builder, TicketAgentTools ticketAgentTools) {
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultTools(ticketAgentTools)
                .build();
    }

    public String triageTicket(UUID ticketId) {
        return chatClient.prompt()
                .user("Triage ticket with id: " + ticketId)
                .call()
                .content();
    }
}