package com.example.gestao.suporte.infraestructure.messaging.outbox;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TicketOutboxEntityTest {

    @Test
    void shouldStartPendingAndTrackFailedAttempt() {
        TicketOutboxEntity entity = entity();

        assertThat(entity.getOutboxStatus()).isEqualTo(TicketOutboxEntity.OutboxStatus.PENDING);
        assertThat(entity.getAttempts()).isZero();

        entity.markFailed("KafkaUnavailable");

        assertThat(entity.getOutboxStatus()).isEqualTo(TicketOutboxEntity.OutboxStatus.PENDING);
        assertThat(entity.getAttempts()).isOne();
        assertThat(entity.getLastError()).isEqualTo("KafkaUnavailable");
    }

    @Test
    void shouldMarkPublishedAndClearError() {
        TicketOutboxEntity entity = entity();
        entity.markFailed("KafkaUnavailable");

        entity.markPublished();

        assertThat(entity.getOutboxStatus()).isEqualTo(TicketOutboxEntity.OutboxStatus.PUBLISHED);
        assertThat(entity.getLastError()).isNull();
    }

    private TicketOutboxEntity entity() {
        Instant now = Instant.parse("2026-12-14T10:15:30Z");
        return new TicketOutboxEntity(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Título",
                "Descrição",
                "OPEN",
                "MEDIUM",
                null,
                now,
                now
        );
    }
}
