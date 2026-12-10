package com.example.gestao.suporte.infraestructure.persistence.mapper;


import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.infraestructure.persistence.entity.TicketJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class TicketPersistenceMapper {

    public TicketJpaEntity toEntity(Ticket ticket) {
        return new TicketJpaEntity(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getAiSummary(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }

    public Ticket toDomain(TicketJpaEntity entity) {
        return Ticket.restore(
                entity.getId(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getPriority(),
                entity.getAiSummary(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
