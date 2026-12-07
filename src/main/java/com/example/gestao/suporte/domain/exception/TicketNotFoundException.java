package com.example.gestao.suporte.domain.exception;

import java.util.UUID;

public class TicketNotFoundException extends RuntimeException {
    public TicketNotFoundException(UUID id) {
        super("Ticket not found exception "+id);
    }
}

