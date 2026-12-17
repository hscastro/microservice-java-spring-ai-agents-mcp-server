package com.example.gestao.suporte.infraestructure.messaging;

import com.example.gestao.suporte.domain.port.out.TicketEvent;
import com.example.gestao.suporte.domain.port.out.TicketEventPublisherPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class KafkaTicketEventPublisher implements TicketEventPublisherPort {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TicketEventMapper mapper;
    private final String topic;

    public KafkaTicketEventPublisher(
            KafkaTemplate<String, Object> kafkaTemplate,
            TicketEventMapper mapper,
            @Value("${app.messaging.ticket-topic:support.tickets.events}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.mapper = mapper;
        this.topic = topic;
    }

    @Override
    public void publish(TicketEvent event) {
        try {
            kafkaTemplate.send(topic, event.id().toString(), mapper.toAvro(event))
                    .get(10, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to publish ticket event id=" + event.id(), exception);
        }
    }
}
