package com.example.gestao.suporte.infraestructure.messaging.outbox;

import com.example.gestao.suporte.domain.port.out.OutboxEvent;
import com.example.gestao.suporte.domain.port.out.TicketEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketOutboxAdapterTest {

    @Mock
    private SpringDataTicketOutboxRepository repository;

    @Test
    void shouldSaveAndMapPendingEvent() {
        TicketOutboxAdapter adapter = new TicketOutboxAdapter(repository);
        TicketEvent event = event();

        adapter.save(event);

        ArgumentCaptor<TicketOutboxEntity> captor = ArgumentCaptor.forClass(TicketOutboxEntity.class);
        verify(repository).save(captor.capture());
        TicketOutboxEntity saved = captor.getValue();
        assertThat(saved.getTicketId()).isEqualTo(event.id());
        assertThat(saved.getReporterId()).isEqualTo(event.reporterId());
        assertThat(saved.getStatus()).isEqualTo("OPEN");
    }

    @Test
    void shouldListPendingEventsAndMarkPublished() {
        TicketOutboxAdapter adapter = new TicketOutboxAdapter(repository);
        TicketOutboxEntity entity = entity();
        when(repository.findByOutboxStatusAndAttemptsLessThan(
                TicketOutboxEntity.OutboxStatus.PENDING,
                10
        )).thenReturn(List.of(entity));
        when(repository.findById(entity.getId())).thenReturn(Optional.of(entity));

        List<OutboxEvent> pending = adapter.findPending(10);
        adapter.markPublished(entity.getId());

        assertThat(pending).hasSize(1);
        assertThat(pending.getFirst().event().id()).isEqualTo(entity.getTicketId());
        assertThat(entity.getOutboxStatus()).isEqualTo(TicketOutboxEntity.OutboxStatus.PUBLISHED);
        verify(repository).save(entity);
    }

    @Test
    void shouldMarkFailed() {
        TicketOutboxAdapter adapter = new TicketOutboxAdapter(repository);
        TicketOutboxEntity entity = entity();
        when(repository.findById(entity.getId())).thenReturn(Optional.of(entity));

        adapter.markFailed(entity.getId(), "KafkaUnavailable");

        assertThat(entity.getAttempts()).isOne();
        assertThat(entity.getLastError()).isEqualTo("KafkaUnavailable");
        verify(repository).save(entity);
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

    private TicketOutboxEntity entity() {
        TicketEvent event = event();
        return new TicketOutboxEntity(
                UUID.randomUUID(),
                event.id(),
                event.reporterId(),
                event.title(),
                event.description(),
                event.status(),
                event.priority(),
                event.aiSummary(),
                event.createdAt(),
                event.updatedAt()
        );
    }
}
