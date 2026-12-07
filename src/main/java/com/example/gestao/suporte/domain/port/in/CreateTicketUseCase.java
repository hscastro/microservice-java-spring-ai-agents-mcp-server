package com.example.gestao.suporte.domain.port.in;

import com.example.gestao.suporte.domain.model.Ticket;

public interface CreateTicketUseCase {
    Ticket createTicket(String title, String description);
}
