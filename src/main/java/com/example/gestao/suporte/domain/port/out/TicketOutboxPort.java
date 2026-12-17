package com.example.gestao.suporte.domain.port.out;

import java.util.List;
import java.util.UUID;

public interface TicketOutboxPort {
    void save(TicketEvent event);

    List<OutboxEvent> findPending(int maxAttempts);

    void markPublished(UUID outboxId);

    void markFailed(UUID outboxId, String error);
}
