package com.example.gestao.suporte.application.service;

import com.example.gestao.suporte.domain.exception.TicketNotFoundException;
import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.in.CreateTicketUseCase;
import com.example.gestao.suporte.domain.port.in.GetTicketUseCase;
import com.example.gestao.suporte.domain.port.in.TriageTicketUseCase;
import com.example.gestao.suporte.domain.port.in.UpdateTicketUseCase;
import com.example.gestao.suporte.domain.port.out.TicketRepositoryPort;
import com.example.gestao.suporte.infraestructure.ai.agents.SupportTriageAgent;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.List;
import java.util.UUID;

@Service
public class TicketApplicationService implements CreateTicketUseCase, GetTicketUseCase, TriageTicketUseCase, UpdateTicketUseCase {

    private final TicketRepositoryPort ticketRepository;
    private final SupportTriageAgent triageAgent;

    public TicketApplicationService(TicketRepositoryPort ticketRepository,@Lazy SupportTriageAgent triageAgent) {
        this.ticketRepository = ticketRepository;
        this.triageAgent = triageAgent;
    }

    @Override
    @Transactional
    public Ticket createTicket(String title, String description) {
        Ticket ticket = Ticket.create(title, description);
        return ticketRepository.save(ticket);
    }

    @Override
    @Transactional(readOnly = true)
    public Ticket getById(UUID id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Ticket> listAll() {
        return ticketRepository.findAll();
    }

    @Override
    public Ticket triageWithAgent(UUID ticketId) {
        // Garante que o ticket existe antes de acionar o LLM
        getById(ticketId);
        triageAgent.triageTicket(ticketId);
        return getById(ticketId);
    }

    @Override
    @Transactional
    public Ticket applyTriageDecision(UUID ticketId, Ticket.Priority priority, String summary) {
        Ticket ticket = getById(ticketId);
        ticket.applyTriage(priority, summary);
        return ticketRepository.save(ticket);
    }

    @Override
    @Transactional
    public Ticket updateTicket(UUID id, String title, String description) {
        Ticket ticket = getById(id);
        ticket.updateDetails(title, description);
        return ticketRepository.save(ticket);
    }
}
