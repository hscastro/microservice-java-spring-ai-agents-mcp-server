package com.example.gestao.suporte.infraestructure.web.dto;

import com.example.gestao.suporte.domain.model.Ticket;
import java.time.Instant;
import java.util.UUID;

public record TicketResponse(
        UUID id,
        UUID reporterId,
        String title,
        String description,
        Ticket.Status status,
        Ticket.Priority priority,
        String aiSummary,
        Instant createdAt,
        Instant updatedAt
) {
    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getReporterId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getAiSummary(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }
}
