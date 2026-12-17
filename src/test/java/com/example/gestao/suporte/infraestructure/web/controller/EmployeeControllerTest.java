package com.example.gestao.suporte.infraestructure.web.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.gestao.suporte.domain.exception.EmployeeNotFoundException;
import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.domain.port.in.CreateEmployeeUseCase;
import com.example.gestao.suporte.domain.port.in.GetEmployeeUseCase;
import com.example.gestao.suporte.domain.port.in.UpdateEmployeeUseCase;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class EmployeeControllerTest {

    @Mock
    private CreateEmployeeUseCase createEmployeeUseCase;

    @Mock
    private GetEmployeeUseCase getEmployeeUseCase;

    @Mock
    private UpdateEmployeeUseCase updateEmployeeUseCase;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        EmployeeController controller = new EmployeeController(
                createEmployeeUseCase,
                getEmployeeUseCase,
                updateEmployeeUseCase
        );
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void shouldListEmployeesWhenNameIsNotProvided() throws Exception {
        Employee employee = Employee.create("Maria Silva", "maria@empresa.com", "Suporte");
        when(getEmployeeUseCase.listAll()).thenReturn(List.of(employee));

        mockMvc.perform(get("/api/v1/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(employee.getId().toString()))
                .andExpect(jsonPath("$[0].name").value("Maria Silva"));
    }

    @Test
    void shouldSearchEmployeesByName() throws Exception {
        Employee employee = Employee.create("Maria Silva", "maria@empresa.com", "Suporte");
        when(getEmployeeUseCase.searchByName("Maria Silva")).thenReturn(List.of(employee));

        mockMvc.perform(get("/api/v1/employees").param("name", "Maria Silva"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Maria Silva"));
    }

    @Test
    void shouldUpdateEmployeeAndReturn200() throws Exception {
        UUID id = UUID.randomUUID();
        Employee employee = Employee.restore(
                id,
                "Maria Silva",
                "maria@empresa.com",
                "Suporte",
                true,
                java.time.Instant.parse("2026-01-01T10:00:00Z"),
                java.time.Instant.parse("2026-01-02T10:00:00Z")
        );
        when(updateEmployeeUseCase.updateEmployee(id, "Maria Silva", "maria@empresa.com", "Suporte"))
                .thenReturn(employee);

        mockMvc.perform(put("/api/v1/employees/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Maria Silva",
                                  "email": "maria@empresa.com",
                                  "department": "Suporte"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.email").value("maria@empresa.com"));
    }

    @Test
    void shouldReturn400WhenUpdateRequestIsInvalid() throws Exception {
        mockMvc.perform(put("/api/v1/employees/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "email": "not-an-email", "department": "Suporte"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"));
    }

    @Test
    void shouldReturn404ProblemDetailWhenEmployeeDoesNotExist() throws Exception {
        UUID missingId = UUID.randomUUID();
        when(updateEmployeeUseCase.updateEmployee(missingId, "Maria", "maria@empresa.com", "Suporte"))
                .thenThrow(new EmployeeNotFoundException(missingId));

        mockMvc.perform(put("/api/v1/employees/{id}", missingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Maria", "email": "maria@empresa.com", "department": "Suporte"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Employee Not Found"));
    }

    @Test
    void shouldReturn409ProblemDetailWhenEmailIsAlreadyRegistered() throws Exception {
        UUID id = UUID.randomUUID();
        when(updateEmployeeUseCase.updateEmployee(id, "Maria", "other@empresa.com", "Suporte"))
                .thenThrow(new IllegalStateException("Employee email already registered"));

        mockMvc.perform(put("/api/v1/employees/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Maria", "email": "other@empresa.com", "department": "Suporte"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Invalid Employee State"));
    }
}
