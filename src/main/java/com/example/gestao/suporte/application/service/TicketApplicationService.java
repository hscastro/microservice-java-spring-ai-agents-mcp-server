package com.example.gestao.suporte.application.service;

import com.example.gestao.suporte.domain.exception.TicketNotFoundException;
import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.in.CreateTicketUseCase;
import com.example.gestao.suporte.domain.port.in.GetTicketUseCase;
import com.example.gestao.suporte.domain.port.in.TriageTicketUseCase;
import com.example.gestao.suporte.domain.port.out.TicketRepositoryPort;
import com.example.gestao.suporte.infraestructure.ai.agents.SupportTriageAgent;


import java.util.List;
import java.util.UUID;


public class TicketApplicationService implements CreateTicketUseCase, GetTicketUseCase, TriageTicketUseCase {

    private final TicketRepositoryPort ticketRepository;
    private final SupportTriageAgent triageAgent;

    public TicketApplicationService(TicketRepositoryPort ticketRepository, SupportTriageAgent triageAgent) {
        this.ticketRepository = ticketRepository;
        this.triageAgent = triageAgent;
    }

    public Ticket createTicket(String title, String description) {
        Ticket ticket = Ticket.create(title, description);
        return ticketRepository.save(ticket);
    }

    public Ticket getById(UUID id) {
//        return ticketRepository.findById(id)
//                .orElseThrow(() -> new TicketNotFoundException(id));
        return null;
    }

    public List<Ticket> listAll() {
        return ticketRepository.findAll();
    }

    public Ticket triageWithAgent(UUID ticketId) {
        // Garante que o ticket existe antes de acionar o LLM
        getById(ticketId);
        //triageAgent.triageTicket(ticketId);
        return getById(ticketId);
    }

    public Ticket applyTriageDecision(UUID ticketId, Ticket.Priority priority, String summary) {
        Ticket ticket = getById(ticketId);
        ticket.applyTriage(priority, summary);
        return ticketRepository.save(ticket);
    }
}
