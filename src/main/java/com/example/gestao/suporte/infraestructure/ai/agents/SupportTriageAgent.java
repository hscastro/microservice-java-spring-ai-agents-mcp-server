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
            2. Classify priority as CRITICAL (production outage, data loss, security breach),
               HIGH (major feature broken for many users, no workaround),
               MEDIUM (partial issue or workaround exists), or LOW (question, cosmetic, minor).
            3. Write a concise summary in Portuguese (max 2 sentences).
            4. Call `saveTicketTriage` to persist the decision.
            5. Respond briefly confirming what was done.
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