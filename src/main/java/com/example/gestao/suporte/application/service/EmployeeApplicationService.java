package com.example.gestao.suporte.application.service;

import com.example.gestao.suporte.domain.exception.EmployeeNotFoundException;
import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.domain.port.in.CreateEmployeeUseCase;
import com.example.gestao.suporte.domain.port.in.GetEmployeeUseCase;
import com.example.gestao.suporte.domain.port.in.UpdateEmployeeUseCase;
import com.example.gestao.suporte.domain.port.out.EmployeeRepositoryPort;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeApplicationService implements
        CreateEmployeeUseCase,
        GetEmployeeUseCase,
        UpdateEmployeeUseCase {

    private static final Logger logger = LoggerFactory.getLogger(EmployeeApplicationService.class);

    private final EmployeeRepositoryPort employeeRepository;

    public EmployeeApplicationService(EmployeeRepositoryPort employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Override
    @Transactional
    public Employee createEmployee(String name, String email, String department) {
        Employee employee = Employee.create(name, email, department);
        if (employeeRepository.existsByEmail(employee.getEmail())) {
            logger.warn("Rejected employee creation because email is already registered");
            throw new IllegalStateException("Employee email already registered");
        }
        Employee created = employeeRepository.save(employee);
        logger.info("Created employee id={}", created.getId());
        return created;
    }

    @Override
    @Transactional(readOnly = true)
    public Employee getById(UUID id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> {
                    logger.warn("Employee not found id={}", id);
                    return new EmployeeNotFoundException(id);
                });
        logger.debug("Retrieved employee id={}", id);
        return employee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Employee> listAll() {
        List<Employee> employees = employeeRepository.findAll();
        logger.debug("Listed {} employees", employees.size());
        return employees;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Employee> searchByName(String name) {
        if (name == null || name.isBlank()) {
            return listAll();
        }
        String normalizedName = name.trim().replaceAll("\\s+", " ");
        List<Employee> employees = employeeRepository.searchByName(normalizedName);
        logger.debug("Found {} employees matching name", employees.size());
        return employees;
    }

    @Override
    @Transactional
    public Employee updateEmployee(UUID id, String name, String email, String department) {
        Employee employee = getById(id);
        employee.updateDetails(name, email, department);
        if (employeeRepository.existsByEmailAndIdNot(employee.getEmail(), id)) {
            logger.warn("Rejected employee update because email is already registered");
            throw new IllegalStateException("Employee email already registered");
        }
        Employee updated = employeeRepository.save(employee);
        logger.info("Updated employee id={}", updated.getId());
        return updated;
    }
}
