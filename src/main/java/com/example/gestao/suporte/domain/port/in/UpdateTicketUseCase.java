package com.example.gestao.suporte.domain.port.in;

import com.example.gestao.suporte.domain.model.Ticket;

import java.util.UUID;

public interface UpdateTicketUseCase {
    Ticket updateTicket(UUID id, String title, String description);
}
