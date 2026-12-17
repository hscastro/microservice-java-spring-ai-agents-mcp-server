package com.example.gestao.suporte.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.gestao.suporte.application.service.EmployeeApplicationService;
import com.example.gestao.suporte.domain.exception.EmployeeNotFoundException;
import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.domain.port.out.EmployeeRepositoryPort;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmployeeApplicationServiceTest {

    @Mock
    private EmployeeRepositoryPort employeeRepository;

    private EmployeeApplicationService service;

    @BeforeEach
    void setUp() {
        service = new EmployeeApplicationService(employeeRepository);
    }

    @Test
    void shouldCreateAndPersistEmployee() {
        when(employeeRepository.existsByEmail("ana@empresa.com")).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> inv.getArgument(0));

        Employee created = service.createEmployee("Ana Lima", "Ana@Empresa.com", "Suporte");

        assertThat(created.getName()).isEqualTo("Ana Lima");
        assertThat(created.getEmail()).isEqualTo("ana@empresa.com");
        assertThat(created.getDepartment()).isEqualTo("Suporte");
        assertThat(created.isActive()).isTrue();
        verify(employeeRepository).save(any(Employee.class));
    }

    @Test
    void shouldRejectDuplicateEmployeeEmail() {
        when(employeeRepository.existsByEmail("ana@empresa.com")).thenReturn(true);

        assertThatThrownBy(() -> service.createEmployee("Ana Lima", "ANA@empresa.com", "Suporte"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Employee email already registered");

        verify(employeeRepository, never()).save(any());
    }

    @Test
    void shouldReturnEmployeeWhenFoundById() {
        Employee employee = Employee.create("Carlos", "carlos@empresa.com", "TI");
        when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));

        Employee found = service.getById(employee.getId());

        assertThat(found).isEqualTo(employee);
    }

    @Test
    void shouldThrowEmployeeNotFoundExceptionWhenIdDoesNotExist() {
        UUID missingId = UUID.randomUUID();
        when(employeeRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(missingId))
                .isInstanceOf(EmployeeNotFoundException.class)
                .hasMessageContaining(missingId.toString());
    }

    @Test
    void shouldListAllEmployees() {
        List<Employee> employees = List.of(
                Employee.create("E1", "e1@empresa.com", "TI"),
                Employee.create("E2", "e2@empresa.com", "RH")
        );
        when(employeeRepository.findAll()).thenReturn(employees);

        assertThat(service.listAll()).hasSize(2);
    }

    @Test
    void shouldSearchEmployeesByNormalizedName() {
        List<Employee> matches = List.of(Employee.create("Maria Silva", "maria@empresa.com", "Suporte"));
        when(employeeRepository.searchByName("Maria Silva")).thenReturn(matches);

        assertThat(service.searchByName("  Maria   Silva  ")).isEqualTo(matches);
    }

    @Test
    void shouldListAllEmployeesWhenNameIsBlank() {
        List<Employee> employees = List.of(Employee.create("Maria", "maria@empresa.com", "Suporte"));
        when(employeeRepository.findAll()).thenReturn(employees);

        assertThat(service.searchByName("   ")).isEqualTo(employees);
        verify(employeeRepository).findAll();
    }

    @Test
    void shouldUpdateEmployeeAndAllowKeepingItsOwnEmail() {
        Employee employee = Employee.create("Maria", "maria@empresa.com", "Suporte");
        when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
        when(employeeRepository.existsByEmailAndIdNot("maria@empresa.com", employee.getId())).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> inv.getArgument(0));

        Employee updated = service.updateEmployee(
                employee.getId(),
                "Maria Silva",
                "MARIA@EMPRESA.COM",
                "Operações"
        );

        assertThat(updated.getName()).isEqualTo("Maria Silva");
        assertThat(updated.getEmail()).isEqualTo("maria@empresa.com");
        assertThat(updated.getDepartment()).isEqualTo("Operações");
        verify(employeeRepository).existsByEmailAndIdNot("maria@empresa.com", employee.getId());
        verify(employeeRepository).save(employee);
    }

    @Test
    void shouldRejectUpdatingEmployeeToAnotherEmployeesEmail() {
        Employee employee = Employee.create("Maria", "maria@empresa.com", "Suporte");
        when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
        when(employeeRepository.existsByEmailAndIdNot("other@empresa.com", employee.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.updateEmployee(
                employee.getId(),
                "Maria",
                "other@empresa.com",
                "Suporte"
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Employee email already registered");

        verify(employeeRepository, never()).save(any());
    }

    @Test
    void shouldThrowEmployeeNotFoundWhenUpdatingMissingEmployee() {
        UUID missingId = UUID.randomUUID();
        when(employeeRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateEmployee(
                missingId,
                "Maria",
                "maria@empresa.com",
                "Suporte"
        ))
                .isInstanceOf(EmployeeNotFoundException.class);

        verify(employeeRepository, never()).save(any());
    }
}
