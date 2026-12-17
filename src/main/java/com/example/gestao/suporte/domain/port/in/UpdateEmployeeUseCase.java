package com.example.gestao.suporte.domain.port.in;

import com.example.gestao.suporte.domain.model.Employee;
import java.util.UUID;

public interface UpdateEmployeeUseCase {
    Employee updateEmployee(UUID id, String name, String email, String department);
}
