package com.example.gestao.suporte.infraestructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.infraestructure.persistence.entity.TicketJpaEntity;
import com.example.gestao.suporte.infraestructure.persistence.mapper.TicketPersistenceMapper;
import com.example.gestao.suporte.infraestructure.persistence.repository.SpringDataTicketRepository;
import com.example.gestao.suporte.infraestructure.persistence.repository.TicketRepositoryAdapter;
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

    @Spy
    private TicketPersistenceMapper mapper = new TicketPersistenceMapper();

    @InjectMocks
    private TicketRepositoryAdapter adapter;

    @Test
    void shouldSaveAndMapBackToDomain() {
        Ticket domainTicket = Ticket.create("Bug", "Descrição");
        when(jpaRepository.save(any(TicketJpaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket saved = adapter.save(domainTicket);

        assertThat(saved.getId()).isEqualTo(domainTicket.getId());
        assertThat(saved.getTitle()).isEqualTo("Bug");
        assertThat(saved.getStatus()).isEqualTo(Ticket.Status.OPEN);
    }

    @Test
    void shouldFindByIdAndListAll() {
        Ticket domainTicket = Ticket.create("Bug 2", "Descrição 2");
        TicketJpaEntity entity = mapper.toEntity(domainTicket);

        when(jpaRepository.findById(domainTicket.getId())).thenReturn(Optional.of(entity));
        when(jpaRepository.findAll()).thenReturn(List.of(entity));

        assertThat(adapter.findById(domainTicket.getId())).isPresent();
        assertThat(adapter.findAll()).hasSize(1);
    }
}
