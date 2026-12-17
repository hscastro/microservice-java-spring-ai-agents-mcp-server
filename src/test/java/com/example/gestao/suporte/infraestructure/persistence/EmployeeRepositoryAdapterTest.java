package com.example.gestao.suporte.infraestructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.infraestructure.persistence.entity.EmployeeJpaEntity;
import com.example.gestao.suporte.infraestructure.persistence.mapper.EmployeePersistenceMapper;
import com.example.gestao.suporte.infraestructure.persistence.repository.EmployeeRepositoryAdapter;
import com.example.gestao.suporte.infraestructure.persistence.repository.SpringDataEmployeeRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmployeeRepositoryAdapterTest {

    @Mock
    private SpringDataEmployeeRepository jpaRepository;

    @Spy
    private EmployeePersistenceMapper mapper = new EmployeePersistenceMapper();

    @InjectMocks
    private EmployeeRepositoryAdapter adapter;

    @Test
    void shouldSaveAndMapBackToDomain() {
        Employee employee = Employee.create("Ana", "ana@empresa.com", "Produto");
        when(jpaRepository.save(any(EmployeeJpaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        Employee saved = adapter.save(employee);

        assertThat(saved.getId()).isEqualTo(employee.getId());
        assertThat(saved.getName()).isEqualTo("Ana");
        assertThat(saved.getEmail()).isEqualTo("ana@empresa.com");
        assertThat(saved.isActive()).isTrue();
    }

    @Test
    void shouldFindByIdListAllAndCheckExistsByEmail() {
        Employee employee = Employee.create("Bruno", "bruno@empresa.com", "TI");
        Employee matching = Employee.create("Bruno Santos", "bruno.santos@empresa.com", "TI");
        EmployeeJpaEntity entity = mapper.toEntity(employee);
        EmployeeJpaEntity matchingEntity = mapper.toEntity(matching);

        when(jpaRepository.findById(employee.getId())).thenReturn(Optional.of(entity));
        when(jpaRepository.findAll()).thenReturn(List.of(entity));
        when(jpaRepository.findByNameContainingIgnoreCase("Bruno")).thenReturn(List.of(entity, matchingEntity));
        when(jpaRepository.existsByEmail("bruno@empresa.com")).thenReturn(true);
        when(jpaRepository.existsByEmailAndIdNot("bruno@empresa.com", employee.getId())).thenReturn(false);

        assertThat(adapter.findById(employee.getId())).isPresent();
        assertThat(adapter.findAll()).hasSize(1);
        assertThat(adapter.searchByName("Bruno")).extracting(Employee::getName)
                .containsExactly("Bruno", "Bruno Santos");
        assertThat(adapter.existsByEmail("bruno@empresa.com")).isTrue();
        assertThat(adapter.existsByEmailAndIdNot("bruno@empresa.com", employee.getId())).isFalse();
    }

    @Test
    void shouldReturnNoEmployeesWhenNameSearchHasNoMatches() {
        when(jpaRepository.findByNameContainingIgnoreCase("missing")).thenReturn(List.of());

        assertThat(adapter.searchByName("missing")).isEmpty();
    }
}
