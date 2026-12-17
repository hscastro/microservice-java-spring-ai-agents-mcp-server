package com.example.gestao.suporte.infraestructure.messaging.outbox;

import com.example.gestao.suporte.domain.port.out.OutboxEvent;
import com.example.gestao.suporte.domain.port.out.TicketEvent;
import com.example.gestao.suporte.domain.port.out.TicketOutboxPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class TicketOutboxAdapter implements TicketOutboxPort {

    private final SpringDataTicketOutboxRepository repository;

    public TicketOutboxAdapter(SpringDataTicketOutboxRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(TicketEvent event) {
        repository.save(new TicketOutboxEntity(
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
        ));
    }

    @Override
    public List<OutboxEvent> findPending(int maxAttempts) {
        return repository.findByOutboxStatusAndAttemptsLessThan(
                        TicketOutboxEntity.OutboxStatus.PENDING,
                        maxAttempts
                ).stream()
                .map(entity -> new OutboxEvent(entity.getId(), new TicketEvent(
                        entity.getTicketId(),
                        entity.getReporterId(),
                        entity.getTitle(),
                        entity.getDescription(),
                        entity.getStatus(),
                        entity.getPriority(),
                        entity.getAiSummary(),
                        entity.getCreatedAt(),
                        entity.getUpdatedAt()
                )))
                .toList();
    }

    @Override
    public void markPublished(UUID outboxId) {
        repository.findById(outboxId).ifPresent(entity -> {
            entity.markPublished();
            repository.save(entity);
        });
    }

    @Override
    public void markFailed(UUID outboxId, String error) {
        repository.findById(outboxId).ifPresent(entity -> {
            entity.markFailed(error);
            repository.save(entity);
        });
    }
}
