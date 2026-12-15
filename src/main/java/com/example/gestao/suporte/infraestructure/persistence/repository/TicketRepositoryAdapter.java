package com.example.gestao.suporte.infraestructure.persistence.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.out.TicketRepositoryPort;
import com.example.gestao.suporte.infraestructure.persistence.entity.EmployeeJpaEntity;
import com.example.gestao.suporte.infraestructure.persistence.entity.TicketJpaEntity;
import com.example.gestao.suporte.infraestructure.persistence.mapper.TicketPersistenceMapper;
import org.springframework.stereotype.Component;

@Component
public class TicketRepositoryAdapter implements TicketRepositoryPort {

    private final SpringDataTicketRepository jpaRepository;
    private final SpringDataEmployeeRepository employeeJpaRepository;
    private final TicketPersistenceMapper mapper;

    public TicketRepositoryAdapter(
            SpringDataTicketRepository jpaRepository,
            SpringDataEmployeeRepository employeeJpaRepository,
            TicketPersistenceMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.employeeJpaRepository = employeeJpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Ticket save(Ticket ticket) {
        EmployeeJpaEntity reporter = employeeJpaRepository.getReferenceById(ticket.getReporterId());
        TicketJpaEntity saved = jpaRepository.save(mapper.toEntity(ticket, reporter));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Ticket> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Ticket> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }
}