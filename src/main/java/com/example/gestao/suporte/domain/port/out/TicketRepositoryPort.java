package com.example.gestao.suporte.domain.port.out;

import com.example.gestao.suporte.domain.model.Ticket;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepositoryPort {
    Ticket save(Ticket ticket);
    Optional<Ticket> findById(UUID id);
    List<Ticket> findAll();
}
