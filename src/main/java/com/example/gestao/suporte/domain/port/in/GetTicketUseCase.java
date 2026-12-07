package com.example.gestao.suporte.domain.port.in;

import com.example.gestao.suporte.domain.model.Ticket;

import java.util.List;
import java.util.UUID;

public interface GetTicketUseCase {
    Ticket getById(UUID id);
    List<Ticket> listAll();
}
