package com.example.gestao.suporte.infraestructure.messaging;

import com.example.gestao.suporte.domain.port.out.TicketEvent;
import org.apache.avro.generic.GenericRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaTicketEventPublisherTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void shouldPublishTicketEventWithTicketIdAsKey() {
        TicketEvent event = event();
        when(kafkaTemplate.send(eq("support.tickets.events"), eq(event.id().toString()), any(GenericRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        new KafkaTicketEventPublisher(kafkaTemplate, new TicketEventMapper(), "support.tickets.events")
                .publish(event);
    }

    @Test
    void shouldThrowExplicitFailureWhenKafkaSendFails() {
        TicketEvent event = event();
        CompletableFuture<SendResult<String, Object>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new ExecutionException(new RuntimeException("broker unavailable")));
        when(kafkaTemplate.send(eq("support.tickets.events"), eq(event.id().toString()), any(GenericRecord.class)))
                .thenReturn(failed);

        assertThatThrownBy(() -> new KafkaTicketEventPublisher(
                kafkaTemplate,
                new TicketEventMapper(),
                "support.tickets.events"
        ).publish(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(event.id().toString());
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
