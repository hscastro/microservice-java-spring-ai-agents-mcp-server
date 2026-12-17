package com.example.gestao.suporte.infraestructure.persistence.mapper;

import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.infraestructure.persistence.entity.EmployeeJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class EmployeePersistenceMapper {

    public EmployeeJpaEntity toEntity(Employee employee) {
        return new EmployeeJpaEntity(
                employee.getId(),
                employee.getName(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.isActive(),
                employee.getCreatedAt(),
                employee.getUpdatedAt()
        );
    }

    public Employee toDomain(EmployeeJpaEntity entity) {
        return Employee.restore(
                entity.getId(),
                entity.getName(),
                entity.getEmail(),
                entity.getDepartment(),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
