package com.example.gestao.suporte.infraestructure.web.dto;

import com.example.gestao.suporte.domain.model.Employee;
import java.time.Instant;
import java.util.UUID;

public record EmployeeResponse(
        UUID id,
        String name,
        String email,
        String department,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static EmployeeResponse from(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getName(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.isActive(),
                employee.getCreatedAt(),
                employee.getUpdatedAt()
        );
    }
}
