package com.example.gestao.suporte.infraestructure.web.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import com.example.gestao.suporte.domain.exception.TicketNotFoundException;
import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.in.CreateTicketUseCase;
import com.example.gestao.suporte.domain.port.in.GetTicketUseCase;
import com.example.gestao.suporte.domain.port.in.TriageTicketUseCase;
import com.example.gestao.suporte.domain.port.in.UpdateTicketUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class TicketControllerTest {

    private static final UUID REPORTER_ID =
            UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Mock
    private CreateTicketUseCase createTicketUseCase;

    @Mock
    private GetTicketUseCase getTicketUseCase;

    @Mock
    private TriageTicketUseCase triageTicketUseCase;

    @Mock
    private UpdateTicketUseCase updateTicketUseCase;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        TicketController controller = new TicketController(
                createTicketUseCase,
                getTicketUseCase,
                triageTicketUseCase,
                updateTicketUseCase
        );
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void shouldCreateTicketAndReturn201WithLocationHeader() throws Exception {
        Ticket created = Ticket.create("Erro checkout", "HTTP 500", REPORTER_ID);
        when(createTicketUseCase.createTicket("Erro checkout", "HTTP 500", REPORTER_ID)).thenReturn(created);

        mockMvc.perform(post("/api/v1/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Erro checkout", "description": "HTTP 500", "reporterId": "11111111-1111-1111-1111-111111111111"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/tickets/" + created.getId()))
                .andExpect(jsonPath("$.id").value(created.getId().toString()))
                .andExpect(jsonPath("$.reporterId").value(REPORTER_ID.toString()))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void shouldReturn400WhenRequestValidationFails() throws Exception {
        mockMvc.perform(post("/api/v1/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "", "description": ""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldListAndGetTicketById() throws Exception {
        Ticket ticket = Ticket.create("Bug", "Descrição", REPORTER_ID);
        when(getTicketUseCase.listAll()).thenReturn(List.of(ticket));
        when(getTicketUseCase.getById(ticket.getId())).thenReturn(ticket);

        mockMvc.perform(get("/api/v1/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Bug"));

        mockMvc.perform(get("/api/v1/tickets/{id}", ticket.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ticket.getId().toString()));
    }

    @Test
    void shouldTriageTicketSuccessfully() throws Exception {
        Ticket triaged = Ticket.create("Bug", "Descrição", REPORTER_ID);
        triaged.applyTriage(Ticket.Priority.HIGH, "Resumo IA");
        when(triageTicketUseCase.triageWithAgent(triaged.getId())).thenReturn(triaged);

        mockMvc.perform(post("/api/v1/tickets/{id}/triage", triaged.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TRIAGED"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.aiSummary").value("Resumo IA"));
    }

    @Test
    void shouldReturn404ProblemDetailWhenTicketNotFound() throws Exception {
        UUID missingId = UUID.randomUUID();
        when(getTicketUseCase.getById(missingId)).thenThrow(new TicketNotFoundException(missingId));

        mockMvc.perform(get("/api/v1/tickets/{id}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Ticket Not Found"));
    }

    @Test
    void shouldReturn409ProblemDetailWhenTicketStateIsInvalid() throws Exception {
        UUID ticketId = UUID.randomUUID();
        when(triageTicketUseCase.triageWithAgent(ticketId))
                .thenThrow(new IllegalStateException("Cannot triage a resolved ticket"));

        mockMvc.perform(post("/api/v1/tickets/{id}/triage", ticketId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Invalid Ticket State"));
    }

    @Test
    void shouldUpdateTicketAndReturn200() throws Exception {
        Ticket ticket = Ticket.create("Título antigo", "Descrição antiga", REPORTER_ID);
        ticket.updateDetails("Título novo", "Descrição nova");
        when(updateTicketUseCase.updateTicket(ticket.getId(), "Título novo", "Descrição nova"))
                .thenReturn(ticket);

        mockMvc.perform(put("/api/v1/tickets/{id}", ticket.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Título novo", "description": "Descrição nova"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ticket.getId().toString()))
                .andExpect(jsonPath("$.title").value("Título novo"))
                .andExpect(jsonPath("$.description").value("Descrição nova"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"));
    }

    @Test
    void shouldReturn400WhenUpdateRequestValidationFails() throws Exception {
        mockMvc.perform(put("/api/v1/tickets/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "", "description": ""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn404ProblemDetailWhenUpdatingMissingTicket() throws Exception {
        UUID missingId = UUID.randomUUID();
        when(updateTicketUseCase.updateTicket(missingId, "Título novo", "Descrição nova"))
                .thenThrow(new TicketNotFoundException(missingId));

        mockMvc.perform(put("/api/v1/tickets/{id}", missingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Título novo", "description": "Descrição nova"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Ticket Not Found"));
    }

    @Test
    void shouldReturn409ProblemDetailWhenUpdatingResolvedTicket() throws Exception {
        UUID ticketId = UUID.randomUUID();
        when(updateTicketUseCase.updateTicket(ticketId, "Título novo", "Descrição nova"))
                .thenThrow(new IllegalStateException("Cannot update a resolved ticket"));

        mockMvc.perform(put("/api/v1/tickets/{id}", ticketId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Título novo", "description": "Descrição nova"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Invalid Ticket State"));
    }
}