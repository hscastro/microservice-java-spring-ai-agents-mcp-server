package com.example.gestao.suporte.domain.port.in;

import com.example.gestao.suporte.domain.model.Ticket;

import java.util.UUID;

public interface TriageTicketUseCase {
    Ticket triageWithAgent(UUID ticketId);
    Ticket applyTriageDecision(UUID ticketId, Ticket.Priority priority, String summary);
}