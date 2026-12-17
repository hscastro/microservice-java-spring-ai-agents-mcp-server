package com.example.gestao.suporte.domain.port.out;

import java.time.Instant;
import java.util.UUID;

public record TicketEvent(
        UUID id,
        UUID reporterId,
        String title,
        String description,
        String status,
        String priority,
        String aiSummary,
        Instant createdAt,
        Instant updatedAt
) {
}
