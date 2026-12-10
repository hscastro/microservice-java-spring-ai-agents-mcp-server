package com.example.gestao.suporte.infraestructure.persistence.repository;

import java.util.UUID;

import com.example.gestao.suporte.infraestructure.persistence.entity.TicketJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataTicketRepository extends JpaRepository<TicketJpaEntity, UUID> {
}
