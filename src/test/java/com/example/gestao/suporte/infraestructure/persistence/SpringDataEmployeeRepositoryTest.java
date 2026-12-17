package com.example.gestao.suporte.infraestructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.infraestructure.persistence.entity.EmployeeJpaEntity;
import com.example.gestao.suporte.infraestructure.persistence.mapper.EmployeePersistenceMapper;
import com.example.gestao.suporte.infraestructure.persistence.repository.SpringDataEmployeeRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class SpringDataEmployeeRepositoryTest {

    @Autowired
    private SpringDataEmployeeRepository repository;

    private final EmployeePersistenceMapper mapper = new EmployeePersistenceMapper();

    @Test
    void shouldSearchEmployeeNamesPartiallyAndIgnoringCase() {
        repository.save(mapper.toEntity(Employee.create("Maria da Silva", "maria@empresa.com", "Suporte")));
        repository.save(mapper.toEntity(Employee.create("João Souza", "joao@empresa.com", "TI")));

        assertThat(repository.findByNameContainingIgnoreCase("MARIA DA"))
                .extracting(EmployeeJpaEntity::getName)
                .containsExactly("Maria da Silva");
        assertThat(repository.findByNameContainingIgnoreCase("inexistente")).isEmpty();
    }

    @Test
    void shouldCheckDuplicateEmailExcludingCurrentEmployeeId() {
        UUID employeeId = UUID.randomUUID();
        repository.save(new EmployeeJpaEntity(
                employeeId,
                "Maria Silva",
                "maria@empresa.com",
                "Suporte",
                true,
                java.time.Instant.now(),
                java.time.Instant.now()
        ));
        UUID otherId = UUID.randomUUID();
        repository.save(new EmployeeJpaEntity(
                otherId,
                "João Souza",
                "joao@empresa.com",
                "TI",
                true,
                java.time.Instant.now(),
                java.time.Instant.now()
        ));

        assertThat(repository.existsByEmailAndIdNot("maria@empresa.com", employeeId)).isFalse();
        assertThat(repository.existsByEmailAndIdNot("maria@empresa.com", otherId)).isTrue();
    }
}
