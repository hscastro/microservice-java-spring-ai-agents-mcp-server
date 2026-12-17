package com.example.gestao.suporte.infraestructure.messaging.outbox;

import com.example.gestao.suporte.domain.port.out.OutboxEvent;
import com.example.gestao.suporte.domain.port.out.TicketEventPublisherPort;
import com.example.gestao.suporte.domain.port.out.TicketOutboxPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.outbox.enabled", havingValue = "true", matchIfMissing = false)
public class TicketOutboxScheduler {

    private static final Logger logger = LoggerFactory.getLogger(TicketOutboxScheduler.class);

    private final TicketOutboxPort outbox;
    private final TicketEventPublisherPort publisher;
    private final int maxAttempts;

    public TicketOutboxScheduler(
            TicketOutboxPort outbox,
            TicketEventPublisherPort publisher,
            @Value("${app.kafka.outbox.max-attempts:10}") int maxAttempts
    ) {
        this.outbox = outbox;
        this.publisher = publisher;
        this.maxAttempts = maxAttempts;
    }

    @Scheduled(fixedDelayString = "${app.kafka.outbox.fixed-delay-ms:1000}")
    public void publishPendingEvents() {
        for (OutboxEvent outboxEvent : outbox.findPending(maxAttempts)) {
            try {
                publisher.publish(outboxEvent.event());
                outbox.markPublished(outboxEvent.outboxId());
            } catch (RuntimeException exception) {
                outbox.markFailed(outboxEvent.outboxId(), exception.getClass().getSimpleName());
                logger.warn("Ticket event publication failed id={} error={}",
                        outboxEvent.event().id(), exception.getClass().getSimpleName());
            }
        }
    }
}
