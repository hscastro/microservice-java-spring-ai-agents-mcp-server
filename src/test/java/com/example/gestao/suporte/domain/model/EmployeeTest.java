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

    @Test
    void shouldUpdateDetailsAndPreserveIdentityAndCreationTime() {
        Instant initialTime = Instant.parse("2026-01-01T10:00:00Z");
        UUID id = UUID.randomUUID();
        Employee employee = Employee.restore(
                id,
                "Ana Lima",
                "ana@empresa.com",
                "Suporte",
                false,
                initialTime,
                initialTime
        );

        employee.updateDetails("  Ana Souza ", " ANA.SOUZA@EMPRESA.COM ", " Produto ");

        assertThat(employee.getId()).isEqualTo(id);
        assertThat(employee.getName()).isEqualTo("Ana Souza");
        assertThat(employee.getEmail()).isEqualTo("ana.souza@empresa.com");
        assertThat(employee.getDepartment()).isEqualTo("Produto");
        assertThat(employee.isActive()).isFalse();
        assertThat(employee.getCreatedAt()).isEqualTo(initialTime);
        assertThat(employee.getUpdatedAt()).isAfter(initialTime);
    }

    @Test
    void shouldNotPartiallyUpdateDetailsWhenAFieldIsInvalid() {
        Employee employee = Employee.create("Ana Lima", "ana@empresa.com", "Suporte");

        assertThatThrownBy(() -> employee.updateDetails("Ana Souza", "ana.souza@empresa.com", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("department");

        assertThat(employee.getName()).isEqualTo("Ana Lima");
        assertThat(employee.getEmail()).isEqualTo("ana@empresa.com");
        assertThat(employee.getDepartment()).isEqualTo("Suporte");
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
