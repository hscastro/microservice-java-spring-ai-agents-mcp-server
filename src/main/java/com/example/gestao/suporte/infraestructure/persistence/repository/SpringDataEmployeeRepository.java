package com.example.gestao.suporte.infraestructure.persistence.repository;

import com.example.gestao.suporte.infraestructure.persistence.entity.EmployeeJpaEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataEmployeeRepository extends JpaRepository<EmployeeJpaEntity, UUID> {
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, UUID id);
    List<EmployeeJpaEntity> findByNameContainingIgnoreCase(String name);
}
