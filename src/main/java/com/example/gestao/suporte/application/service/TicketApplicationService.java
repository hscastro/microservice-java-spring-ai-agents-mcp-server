package com.example.gestao.suporte.application.service;

import com.example.gestao.suporte.domain.exception.EmployeeNotFoundException;
import com.example.gestao.suporte.domain.exception.TicketNotFoundException;
import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.in.CreateTicketUseCase;
import com.example.gestao.suporte.domain.port.in.GetTicketUseCase;
import com.example.gestao.suporte.domain.port.in.TriageTicketUseCase;
import com.example.gestao.suporte.domain.port.in.UpdateTicketUseCase;
import com.example.gestao.suporte.domain.port.out.EmployeeRepositoryPort;
import com.example.gestao.suporte.domain.port.out.TicketEvent;
import com.example.gestao.suporte.domain.port.out.TicketOutboxPort;
import com.example.gestao.suporte.domain.port.out.TicketRepositoryPort;
import com.example.gestao.suporte.infraestructure.ai.agents.SupportTriageAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;


import java.util.List;
import java.util.UUID;

@Service
public class TicketApplicationService implements CreateTicketUseCase, GetTicketUseCase, TriageTicketUseCase, UpdateTicketUseCase {

    private static final Logger logger = LoggerFactory.getLogger(TicketApplicationService.class);

    private final TicketRepositoryPort ticketRepository;
    private final EmployeeRepositoryPort employeeRepository;
    private final SupportTriageAgent triageAgent;
    private final TicketOutboxPort ticketOutbox;

    public TicketApplicationService(
            TicketRepositoryPort ticketRepository,
            EmployeeRepositoryPort employeeRepository,
            @Lazy SupportTriageAgent triageAgent
    ) {
        this(ticketRepository, employeeRepository, triageAgent, null);
    }

    @Autowired
    public TicketApplicationService(
            TicketRepositoryPort ticketRepository,
            EmployeeRepositoryPort employeeRepository,
            @Lazy SupportTriageAgent triageAgent,
            TicketOutboxPort ticketOutbox
    ) {
        this.ticketRepository = ticketRepository;
        this.employeeRepository = employeeRepository;
        this.triageAgent = triageAgent;
        this.ticketOutbox = ticketOutbox;
    }

    @Override
    @Transactional
    public Ticket createTicket(String title, String description, UUID reporterId) {
        Employee reporter = employeeRepository.findById(reporterId)
                .orElseThrow(() -> {
                    logger.warn("Employee not found id={}", reporterId);
                    return new EmployeeNotFoundException(reporterId);
                });
        if (!reporter.isActive()) {
            logger.warn("Rejected ticket creation for inactive employee id={}", reporterId);
            throw new IllegalStateException("Inactive employee cannot open a ticket");
        }
        Ticket ticket = Ticket.create(title, description, reporter.getId());
        Ticket created = ticketRepository.save(ticket);
        saveOutboxEvent(created);
        logger.info("Created ticket id={}", created.getId());
        return created;
    }

    @Override
    @Transactional(readOnly = true)
    public Ticket getById(UUID id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> {
                    logger.warn("Ticket not found id={}", id);
                    return new TicketNotFoundException(id);
                });
        logger.debug("Retrieved ticket id={}", id);
        return ticket;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Ticket> listAll() {
        List<Ticket> tickets = ticketRepository.findAll();
        logger.debug("Listed {} tickets", tickets.size());
        return tickets;
    }

    @Override
    public Ticket triageWithAgent(UUID ticketId) {
        getById(ticketId);
        logger.info("Starting AI triage for ticket id={}", ticketId);
        try {
            triageAgent.triageTicket(ticketId);
        } catch (RuntimeException exception) {
            logger.error("AI triage failed for ticket id={} with {}", ticketId, exception.getClass().getSimpleName());
            throw exception;
        }
        Ticket triaged = getById(ticketId);
        logger.info(
                "Completed AI triage for ticket id={} status={} priority={}",
                ticketId,
                triaged.getStatus(),
                triaged.getPriority()
        );
        return triaged;
    }

    @Override
    @Transactional
    public Ticket applyTriageDecision(UUID ticketId, Ticket.Priority priority, String summary) {
        Ticket ticket = getById(ticketId);
        try {
            ticket.applyTriage(priority, summary);
        } catch (IllegalStateException exception) {
            logger.warn("Rejected triage decision for ticket id={} because of invalid state", ticketId);
            throw exception;
        }
        Ticket updated = ticketRepository.save(ticket);
        saveOutboxEvent(updated);
        logger.info("Applied triage decision for ticket id={} priority={}", ticketId, priority);
        return updated;
    }

    @Override
    @Transactional
    public Ticket updateTicket(UUID id, String title, String description) {
        Ticket ticket = getById(id);
        try {
            ticket.updateDetails(title, description);
        } catch (IllegalStateException exception) {
            logger.warn("Rejected update for ticket id={} because of invalid state", id);
            throw exception;
        }
        Ticket updated = ticketRepository.save(ticket);
        saveOutboxEvent(updated);
        logger.info("Updated ticket id={}", id);
        return updated;
    }

    private void saveOutboxEvent(Ticket ticket) {
        if (ticketOutbox == null) {
            return;
        }
        ticketOutbox.save(new TicketEvent(
                ticket.getId(),
                ticket.getReporterId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus().name(),
                ticket.getPriority().name(),
                ticket.getAiSummary(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        ));
    }
}
