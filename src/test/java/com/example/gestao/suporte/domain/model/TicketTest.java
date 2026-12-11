package com.example.gestao.suporte.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TicketTest {


    @Test
    void shouldCreateTicketWithDefaultOpenStatusAndMediumPriority() {
        Ticket ticket = Ticket.create("  Erro no checkout  ", "  HTTP 500 ao pagar  ");

        assertThat(ticket.getId()).isNotNull();
        assertThat(ticket.getTitle()).isEqualTo("Erro no checkout");
        assertThat(ticket.getDescription()).isEqualTo("HTTP 500 ao pagar");
        assertThat(ticket.getStatus()).isEqualTo(Ticket.Status.OPEN);
        assertThat(ticket.getPriority()).isEqualTo(Ticket.Priority.MEDIUM);
        assertThat(ticket.getAiSummary()).isNull();
        assertThat(ticket.getCreatedAt()).isNotNull();
        assertThat(ticket.getUpdatedAt()).isEqualTo(ticket.getCreatedAt());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankTitleOnCreate(String invalidTitle) {
        assertThatThrownBy(() -> Ticket.create(invalidTitle, "Descrição válida"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("title");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankDescriptionOnCreate(String invalidDescription) {
        assertThatThrownBy(() -> Ticket.create("Título válido", invalidDescription))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("description");
    }

    @Test
    void shouldApplyTriageAndUpdateStatusPriorityAndSummary() {
        Ticket ticket = Ticket.create("Falha SSO", "Erro 502 intermitente");

        ticket.applyTriage(Ticket.Priority.CRITICAL, "  Falha crítica no login SSO.  ");

        assertThat(ticket.getStatus()).isEqualTo(Ticket.Status.TRIAGED);
        assertThat(ticket.getPriority()).isEqualTo(Ticket.Priority.CRITICAL);
        assertThat(ticket.getAiSummary()).isEqualTo("Falha crítica no login SSO.");
        assertThat(ticket.getUpdatedAt()).isAfterOrEqualTo(ticket.getCreatedAt());
    }

    @Test
    void shouldThrowWhenTriagingResolvedTicket() {
        Instant now = Instant.now();
        Ticket resolved = Ticket.restore(
                UUID.randomUUID(),
                "Bug corrigido",
                "Detalhes",
                Ticket.Status.RESOLVED,
                Ticket.Priority.LOW,
                "Resumo antigo",
                now,
                now
        );

        assertThatThrownBy(() -> resolved.applyTriage(Ticket.Priority.HIGH, "Novo resumo"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Cannot triage a resolved ticket");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankSummaryOnTriage(String invalidSummary) {
        Ticket ticket = Ticket.create("Título", "Descrição");

        assertThatThrownBy(() -> ticket.applyTriage(Ticket.Priority.HIGH, invalidSummary))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("aiSummary");
    }

    @Test
    void shouldRejectNullPriorityOnTriage() {
        Ticket ticket = Ticket.create("Título", "Descrição");

        assertThatThrownBy(() -> ticket.applyTriage(null, "Resumo válido"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("priority");
    }

    @Test
    void shouldUpdateTicketDetailsAndRefreshUpdatedAt() {
        Instant initialTime = Instant.parse("2026-01-01T10:00:00Z");
        Ticket ticket = Ticket.restore(
                UUID.randomUUID(),
                "Título inicial",
                "Descrição inicial",
                Ticket.Status.OPEN,
                Ticket.Priority.MEDIUM,
                null,
                initialTime,
                initialTime
        );

        ticket.updateDetails("  Novo título  ", "  Nova descrição  ");

        assertThat(ticket.getTitle()).isEqualTo("Novo título");
        assertThat(ticket.getDescription()).isEqualTo("Nova descrição");
        assertThat(ticket.getStatus()).isEqualTo(Ticket.Status.OPEN);
        assertThat(ticket.getPriority()).isEqualTo(Ticket.Priority.MEDIUM);
        assertThat(ticket.getCreatedAt()).isEqualTo(initialTime);
        assertThat(ticket.getUpdatedAt()).isAfter(initialTime);
    }

    @Test
    void shouldThrowWhenUpdatingResolvedTicket() {
        Instant now = Instant.now();
        Ticket resolved = Ticket.restore(
                UUID.randomUUID(),
                "Bug corrigido",
                "Detalhes",
                Ticket.Status.RESOLVED,
                Ticket.Priority.LOW,
                "Resumo antigo",
                now,
                now
        );

        assertThatThrownBy(() -> resolved.updateDetails("Novo título", "Nova descrição"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Cannot update a resolved ticket");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankTitleOnUpdate(String invalidTitle) {
        Ticket ticket = Ticket.create("Título", "Descrição");

        assertThatThrownBy(() -> ticket.updateDetails(invalidTitle, "Descrição válida"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("title");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankDescriptionOnUpdate(String invalidDescription) {
        Ticket ticket = Ticket.create("Título", "Descrição");

        assertThatThrownBy(() -> ticket.updateDetails("Título válido", invalidDescription))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("description");
    }
}