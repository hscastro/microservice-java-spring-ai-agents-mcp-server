package com.example.gestao.suporte.domain.port.out;

import java.util.UUID;

public record OutboxEvent(UUID outboxId, TicketEvent event) {
}
