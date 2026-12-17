package com.example.gestao.suporte.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.gestao.suporte.application.service.TicketApplicationService;
import com.example.gestao.suporte.domain.exception.EmployeeNotFoundException;
import com.example.gestao.suporte.domain.exception.TicketNotFoundException;
import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.out.EmployeeRepositoryPort;
import com.example.gestao.suporte.domain.port.out.TicketRepositoryPort;
import com.example.gestao.suporte.infraestructure.ai.agents.SupportTriageAgent;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;

@ExtendWith(MockitoExtension.class)
class TicketApplicationServiceTest {

    @Mock
    private TicketRepositoryPort ticketRepository;

    @Mock
    private EmployeeRepositoryPort employeeRepository;

    @Mock
    private SupportTriageAgent triageAgent;

    private TicketApplicationService service;

    @BeforeEach
    void setUp() {
        service = new TicketApplicationService(ticketRepository, employeeRepository, triageAgent);
    }

    @Test
    void shouldCreateAndPersistTicketLinkedToActiveEmployee() {
        Employee reporter = Employee.create("Maria Silva", "maria@empresa.com", "Suporte");
        when(employeeRepository.findById(reporter.getId())).thenReturn(Optional.of(reporter));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket created = service.createTicket("Erro API", "Timeout no gateway", reporter.getId());

        assertThat(created.getTitle()).isEqualTo("Erro API");
        assertThat(created.getReporterId()).isEqualTo(reporter.getId());
        assertThat(created.getStatus()).isEqualTo(Ticket.Status.OPEN);
        verify(ticketRepository).save(any(Ticket.class));
    }

    @Test
    void shouldThrowEmployeeNotFoundWhenCreatingTicketForUnknownReporter() {
        UUID missingEmployeeId = UUID.randomUUID();
        when(employeeRepository.findById(missingEmployeeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createTicket("Erro API", "Timeout", missingEmployeeId))
                .isInstanceOf(EmployeeNotFoundException.class)
                .hasMessageContaining(missingEmployeeId.toString());

        verify(ticketRepository, never()).save(any());
    }

    @Test
    void shouldRejectTicketCreationWhenEmployeeIsInactive() {
        Employee inactive = Employee.create("João", "joao@empresa.com", "Operações");
        inactive.deactivate();
        when(employeeRepository.findById(inactive.getId())).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> service.createTicket("Erro API", "Timeout", inactive.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Inactive employee cannot open a ticket");

        verify(ticketRepository, never()).save(any());
    }

    @Test
    void shouldLogCreatedTicketIdWithoutTicketContent() {
        Employee reporter = Employee.create("Maria Silva", "maria@empresa.com", "Suporte");
        Logger logger = (Logger) LoggerFactory.getLogger(TicketApplicationService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        when(employeeRepository.findById(reporter.getId())).thenReturn(Optional.of(reporter));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        try {
            Ticket created = service.createTicket("Private title", "Private description", reporter.getId());

            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .containsExactly("Created ticket id=" + created.getId());
            assertThat(appender.list.getFirst().getFormattedMessage())
                    .doesNotContain("Private title", "Private description");
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    void shouldReturnTicketWhenFoundById() {
        Ticket ticket = Ticket.create("Título", "Descrição", UUID.randomUUID());
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        Ticket result = service.getById(ticket.getId());

        assertThat(result).isEqualTo(ticket);
    }

    @Test
    void shouldThrowTicketNotFoundExceptionWhenIdDoesNotExist() {
        UUID missingId = UUID.randomUUID();
        when(ticketRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(missingId))
                .isInstanceOf(TicketNotFoundException.class)
                .hasMessageContaining(missingId.toString());
    }

    @Test
    void shouldListAllTickets() {
        UUID reporterId = UUID.randomUUID();
        List<Ticket> tickets = List.of(
                Ticket.create("Ticket 1", "Desc 1", reporterId),
                Ticket.create("Ticket 2", "Desc 2", reporterId)
        );
        when(ticketRepository.findAll()).thenReturn(tickets);

        assertThat(service.listAll()).hasSize(2);
    }

    @Test
    void shouldTriggerAgentAndReturnUpdatedTicketOnTriage() {
        UUID reporterId = UUID.randomUUID();
        Ticket initial = Ticket.create("Checkout fora", "Erro 500", reporterId);
        Ticket triaged = Ticket.restore(
                initial.getId(),
                reporterId,
                initial.getTitle(),
                initial.getDescription(),
                Ticket.Status.TRIAGED,
                Ticket.Priority.CRITICAL,
                "Incidente crítico no checkout.",
                initial.getCreatedAt(),
                initial.getUpdatedAt()
        );

        when(ticketRepository.findById(initial.getId()))
                .thenReturn(Optional.of(initial))
                .thenReturn(Optional.of(triaged));

        Ticket result = service.triageWithAgent(initial.getId());

        verify(triageAgent).triageTicket(initial.getId());
        assertThat(result.getStatus()).isEqualTo(Ticket.Status.TRIAGED);
        assertThat(result.getPriority()).isEqualTo(Ticket.Priority.CRITICAL);
    }

    @Test
    void shouldNotCallAgentWhenTicketDoesNotExist() {
        UUID missingId = UUID.randomUUID();
        when(ticketRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.triageWithAgent(missingId))
                .isInstanceOf(TicketNotFoundException.class);

        verify(triageAgent, never()).triageTicket(any());
    }

    @Test
    void shouldLogTriageFailureWithoutExceptionDetails() {
        Ticket ticket = Ticket.create("Título privado", "Descrição privada", UUID.randomUUID());
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));
        doThrow(new IllegalStateException("private exception details"))
                .when(triageAgent).triageTicket(ticket.getId());

        Logger logger = (Logger) LoggerFactory.getLogger(TicketApplicationService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            assertThatThrownBy(() -> service.triageWithAgent(ticket.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("private exception details");

            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .contains("AI triage failed for ticket id=" + ticket.getId() + " with IllegalStateException");
            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .noneMatch(message -> message.contains("private exception details"));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    void shouldApplyTriageDecisionAndSave() {
        Ticket ticket = Ticket.create("Lentidão", "Consulta demorando 8s", UUID.randomUUID());
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket updated = service.applyTriageDecision(
                ticket.getId(),
                Ticket.Priority.HIGH,
                "Degradação severa de latência."
        );

        assertThat(updated.getStatus()).isEqualTo(Ticket.Status.TRIAGED);
        assertThat(updated.getPriority()).isEqualTo(Ticket.Priority.HIGH);
        assertThat(updated.getAiSummary()).isEqualTo("Degradação severa de latência.");
        verify(ticketRepository).save(ticket);
    }

    @Test
    void shouldUpdateTicketDetailsAndSave() {
        Ticket ticket = Ticket.create("Título antigo", "Descrição antiga", UUID.randomUUID());
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket updated = service.updateTicket(ticket.getId(), "Título atualizado", "Descrição atualizada");

        assertThat(updated.getTitle()).isEqualTo("Título atualizado");
        assertThat(updated.getDescription()).isEqualTo("Descrição atualizada");
        verify(ticketRepository).save(ticket);
    }

    @Test
    void shouldThrowTicketNotFoundExceptionWhenUpdatingMissingTicket() {
        UUID missingId = UUID.randomUUID();
        when(ticketRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateTicket(missingId, "Novo título", "Nova descrição"))
                .isInstanceOf(TicketNotFoundException.class)
                .hasMessageContaining(missingId.toString());

        verify(ticketRepository, never()).save(any());
    }

    @Test
    void shouldLogRejectedUpdateForResolvedTicket() {
        Ticket ticket = Ticket.create("Título", "Descrição", UUID.randomUUID());
        Ticket resolved = Ticket.restore(
                ticket.getId(),
                ticket.getReporterId(),
                ticket.getTitle(),
                ticket.getDescription(),
                Ticket.Status.RESOLVED,
                ticket.getPriority(),
                ticket.getAiSummary(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(resolved));
        Logger logger = (Logger) LoggerFactory.getLogger(TicketApplicationService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            assertThatThrownBy(() -> service.updateTicket(ticket.getId(), "Novo título", "Nova descrição"))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .contains("Rejected update for ticket id=" + ticket.getId() + " because of invalid state");
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }
}
