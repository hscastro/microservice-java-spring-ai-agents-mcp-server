package com.example.gestao.suporte.domain.port.out;

public interface TicketEventPublisherPort {
    void publish(TicketEvent event);
}
