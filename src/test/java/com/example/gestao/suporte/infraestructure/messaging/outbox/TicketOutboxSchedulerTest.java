package com.example.gestao.suporte.infraestructure.messaging.outbox;

import com.example.gestao.suporte.domain.port.out.OutboxEvent;
import com.example.gestao.suporte.domain.port.out.TicketEvent;
import com.example.gestao.suporte.domain.port.out.TicketEventPublisherPort;
import com.example.gestao.suporte.domain.port.out.TicketOutboxPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketOutboxSchedulerTest {

    @Mock
    private TicketOutboxPort outbox;

    @Mock
    private TicketEventPublisherPort publisher;

    @Test
    void shouldPublishPendingEventAndMarkPublished() {
        TicketEvent event = event();
        UUID outboxId = UUID.randomUUID();
        when(outbox.findPending(10)).thenReturn(List.of(new OutboxEvent(outboxId, event)));
        TicketOutboxScheduler scheduler = new TicketOutboxScheduler(outbox, publisher, 10);

        scheduler.publishPendingEvents();

        verify(publisher).publish(event);
        verify(outbox).markPublished(outboxId);
    }

    @Test
    void shouldMarkFailureWithoutStoppingNextEvents() {
        TicketEvent event = event();
        UUID outboxId = UUID.randomUUID();
        when(outbox.findPending(10)).thenReturn(List.of(new OutboxEvent(outboxId, event)));
        doThrow(new IllegalStateException("broker unavailable")).when(publisher).publish(event);
        TicketOutboxScheduler scheduler = new TicketOutboxScheduler(outbox, publisher, 10);

        scheduler.publishPendingEvents();

        verify(outbox).markFailed(outboxId, "IllegalStateException");
    }

    private TicketEvent event() {
        Instant now = Instant.parse("2026-12-14T10:15:30Z");
        return new TicketEvent(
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
