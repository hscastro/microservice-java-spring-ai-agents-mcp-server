package com.example.gestao.suporte.domain.port.in;

import com.example.gestao.suporte.domain.model.Employee;

public interface CreateEmployeeUseCase {
    Employee createEmployee(String name, String email, String department);
}
