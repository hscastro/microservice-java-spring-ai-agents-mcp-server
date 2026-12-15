package com.example.gestao.suporte.infraestructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.infraestructure.persistence.entity.EmployeeJpaEntity;
import com.example.gestao.suporte.infraestructure.persistence.entity.TicketJpaEntity;
import com.example.gestao.suporte.infraestructure.persistence.mapper.EmployeePersistenceMapper;
import com.example.gestao.suporte.infraestructure.persistence.mapper.TicketPersistenceMapper;
import com.example.gestao.suporte.infraestructure.persistence.repository.SpringDataEmployeeRepository;
import com.example.gestao.suporte.infraestructure.persistence.repository.SpringDataTicketRepository;
import com.example.gestao.suporte.infraestructure.persistence.repository.TicketRepositoryAdapter;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TicketRepositoryAdapterTest {

    @Mock
    private SpringDataTicketRepository jpaRepository;

    @Mock
    private SpringDataEmployeeRepository employeeJpaRepository;

    @Spy
    private TicketPersistenceMapper mapper = new TicketPersistenceMapper();

    @InjectMocks
    private TicketRepositoryAdapter adapter;

    private final EmployeePersistenceMapper employeeMapper = new EmployeePersistenceMapper();

    @Test
    void shouldSaveAndMapBackToDomain() {
        Employee employee = Employee.create("Maria", "maria@empresa.com", "Suporte");
        EmployeeJpaEntity employeeEntity = employeeMapper.toEntity(employee);
        Ticket domainTicket = Ticket.create("Bug", "Descrição", employee.getId());

        when(employeeJpaRepository.getReferenceById(employee.getId())).thenReturn(employeeEntity);
        when(jpaRepository.save(any(TicketJpaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket saved = adapter.save(domainTicket);

        assertThat(saved.getId()).isEqualTo(domainTicket.getId());
        assertThat(saved.getReporterId()).isEqualTo(employee.getId());
        assertThat(saved.getTitle()).isEqualTo("Bug");
        assertThat(saved.getStatus()).isEqualTo(Ticket.Status.OPEN);
    }

    @Test
    void shouldFindByIdAndListAll() {
        Employee employee = Employee.create("João", "joao@empresa.com", "TI");
        EmployeeJpaEntity employeeEntity = employeeMapper.toEntity(employee);
        Ticket domainTicket = Ticket.create("Bug 2", "Descrição 2", employee.getId());
        TicketJpaEntity entity = mapper.toEntity(domainTicket, employeeEntity);

        when(jpaRepository.findById(domainTicket.getId())).thenReturn(Optional.of(entity));
        when(jpaRepository.findAll()).thenReturn(List.of(entity));

        assertThat(adapter.findById(domainTicket.getId()))
                .isPresent()
                .get()
                .extracting(Ticket::getReporterId)
                .isEqualTo(employee.getId());
        assertThat(adapter.findAll()).hasSize(1);
    }
}
