package com.example.gestao.suporte.infraestructure.messaging;

import com.example.gestao.suporte.domain.port.out.TicketEvent;
import org.apache.avro.generic.GenericRecord;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TicketEventMapperTest {

    @Test
    void shouldMapAllTicketEventFieldsToAvro() {
        UUID id = UUID.randomUUID();
        UUID reporterId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-12-14T10:15:30Z");
        Instant updatedAt = Instant.parse("2026-12-14T11:20:40Z");
        TicketEvent event = new TicketEvent(
                id,
                reporterId,
                "Falha no checkout",
                "Erro HTTP 500",
                "TRIAGED",
                "CRITICAL",
                "Incidente crítico",
                createdAt,
                updatedAt
        );

        GenericRecord record = new TicketEventMapper().toAvro(event);

        assertThat(record.get("id").toString()).isEqualTo(id.toString());
        assertThat(record.get("reporterId").toString()).isEqualTo(reporterId.toString());
        assertThat(record.get("title").toString()).isEqualTo("Falha no checkout");
        assertThat(record.get("description").toString()).isEqualTo("Erro HTTP 500");
        assertThat(record.get("status").toString()).isEqualTo("TRIAGED");
        assertThat(record.get("priority").toString()).isEqualTo("CRITICAL");
        assertThat(record.get("aiSummary").toString()).isEqualTo("Incidente crítico");
        assertThat(record.get("createdAt")).isEqualTo(createdAt.toEpochMilli());
        assertThat(record.get("updatedAt")).isEqualTo(updatedAt.toEpochMilli());
    }

    @Test
    void shouldMapNullAiSummaryToAvro() {
        TicketEvent event = new TicketEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Título",
                "Descrição",
                "OPEN",
                "MEDIUM",
                null,
                Instant.now(),
                Instant.now()
        );

        GenericRecord record = new TicketEventMapper().toAvro(event);

        assertThat(record.get("aiSummary")).isNull();
    }
}
