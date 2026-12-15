package com.example.gestao.suporte.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class EmployeeTest {

    @Test
    void shouldCreateActiveEmployeeWithNormalizedEmail() {
        Employee employee = Employee.create("  Maria Silva  ", "  Maria.Silva@Empresa.COM  ", "  Engenharia  ");

        assertThat(employee.getId()).isNotNull();
        assertThat(employee.getName()).isEqualTo("Maria Silva");
        assertThat(employee.getEmail()).isEqualTo("maria.silva@empresa.com");
        assertThat(employee.getDepartment()).isEqualTo("Engenharia");
        assertThat(employee.isActive()).isTrue();
        assertThat(employee.getCreatedAt()).isNotNull();
        assertThat(employee.getUpdatedAt()).isEqualTo(employee.getCreatedAt());
    }

    @Test
    void shouldRestoreAndDeactivateEmployee() {
        Instant initialTime = Instant.parse("2026-01-01T10:00:00Z");
        UUID id = UUID.randomUUID();
        Employee employee = Employee.restore(
                id,
                "João Souza",
                "joao@empresa.com",
                "Suporte",
                true,
                initialTime,
                initialTime
        );

        employee.deactivate();

        assertThat(employee.getId()).isEqualTo(id);
        assertThat(employee.isActive()).isFalse();
        assertThat(employee.getCreatedAt()).isEqualTo(initialTime);
        assertThat(employee.getUpdatedAt()).isAfter(initialTime);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankName(String invalidName) {
        assertThatThrownBy(() -> Employee.create(invalidName, "ana@empresa.com", "TI"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("name");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankEmail(String invalidEmail) {
        assertThatThrownBy(() -> Employee.create("Ana", invalidEmail, "TI"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("email");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankDepartment(String invalidDepartment) {
        assertThatThrownBy(() -> Employee.create("Ana", "ana@empresa.com", invalidDepartment))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("department");
    }
}
