package com.example.gestao.suporte.infraestructure.messaging.outbox;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataTicketOutboxRepository extends JpaRepository<TicketOutboxEntity, UUID> {
    List<TicketOutboxEntity> findByOutboxStatusAndAttemptsLessThan(
            TicketOutboxEntity.OutboxStatus status,
            int attempts
    );
}
