package com.example.gestao.suporte.infraestructure.messaging;

import com.example.gestao.suporte.domain.port.out.TicketEvent;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.generic.GenericRecordBuilder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class TicketEventMapper {

    private final Schema schema;

    public TicketEventMapper() {
        try (InputStream input = new ClassPathResource("avro/ticket-changed-event.avsc").getInputStream()) {
            this.schema = new Schema.Parser().parse(input);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load TicketChangedEvent Avro schema", exception);
        }
    }

    public GenericRecord toAvro(TicketEvent event) {
        return new GenericRecordBuilder(schema)
                .set("id", event.id().toString())
                .set("reporterId", event.reporterId().toString())
                .set("title", event.title())
                .set("description", event.description())
                .set("status", event.status())
                .set("priority", event.priority())
                .set("aiSummary", event.aiSummary())
                .set("createdAt", event.createdAt().toEpochMilli())
                .set("updatedAt", event.updatedAt().toEpochMilli())
                .build();
    }
}
