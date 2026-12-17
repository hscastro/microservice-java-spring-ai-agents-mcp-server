package com.example.gestao.suporte.infraestructure.persistence.repository;

import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.domain.port.out.EmployeeRepositoryPort;
import com.example.gestao.suporte.infraestructure.persistence.entity.EmployeeJpaEntity;
import com.example.gestao.suporte.infraestructure.persistence.mapper.EmployeePersistenceMapper;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class EmployeeRepositoryAdapter implements EmployeeRepositoryPort {

    private final SpringDataEmployeeRepository jpaRepository;
    private final EmployeePersistenceMapper mapper;

    public EmployeeRepositoryAdapter(
            SpringDataEmployeeRepository jpaRepository,
            EmployeePersistenceMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Employee save(Employee employee) {
        EmployeeJpaEntity saved = jpaRepository.save(mapper.toEntity(employee));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Employee> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Employee> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Employee> searchByName(String name) {
        return jpaRepository.findByNameContainingIgnoreCase(name).stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpaRepository.existsByEmail(email);
    }

    @Override
    public boolean existsByEmailAndIdNot(String email, UUID id) {
        return jpaRepository.existsByEmailAndIdNot(email, id);
    }
}
