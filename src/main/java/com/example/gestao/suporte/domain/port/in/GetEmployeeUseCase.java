package com.example.gestao.suporte.domain.port.in;

import com.example.gestao.suporte.domain.model.Employee;
import java.util.List;
import java.util.UUID;

public interface GetEmployeeUseCase {
    Employee getById(UUID id);
    List<Employee> listAll();
    List<Employee> searchByName(String name);
}
