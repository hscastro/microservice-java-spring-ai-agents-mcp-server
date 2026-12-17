package com.example.gestao.suporte.infraestructure.web.controller;

import com.example.gestao.suporte.domain.exception.EmployeeNotFoundException;
import com.example.gestao.suporte.domain.exception.TicketNotFoundException;
import com.example.gestao.suporte.domain.port.in.CreateTicketUseCase;
import com.example.gestao.suporte.domain.port.in.GetTicketUseCase;
import com.example.gestao.suporte.domain.port.in.TriageTicketUseCase;
import com.example.gestao.suporte.domain.port.in.UpdateTicketUseCase;
import com.example.gestao.suporte.infraestructure.web.dto.CreateTicketRequest;
import com.example.gestao.suporte.infraestructure.web.dto.TicketResponse;
import com.example.gestao.suporte.infraestructure.web.dto.UpdateTicketRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final CreateTicketUseCase createTicketUseCase;
    private final GetTicketUseCase getTicketUseCase;
    private final TriageTicketUseCase triageTicketUseCase;
    private final UpdateTicketUseCase updateTicketUseCase;

    public TicketController(
            CreateTicketUseCase createTicketUseCase,
            GetTicketUseCase getTicketUseCase,
            TriageTicketUseCase triageTicketUseCase,
            UpdateTicketUseCase updateTicketUseCase
    ) {
        this.createTicketUseCase = createTicketUseCase;
        this.getTicketUseCase = getTicketUseCase;
        this.triageTicketUseCase = triageTicketUseCase;
        this.updateTicketUseCase = updateTicketUseCase;
    }

    @PostMapping
    public ResponseEntity<TicketResponse> create(@Valid @RequestBody CreateTicketRequest request) {
        var created = createTicketUseCase.createTicket(
                request.title(),
                request.description(),
                request.reporterId()
        );
        return ResponseEntity
                .created(URI.create("/api/v1/tickets/" + created.getId()))
                .body(TicketResponse.from(created));
    }

    @GetMapping
    public List<TicketResponse> list() {
        return getTicketUseCase.listAll().stream().map(TicketResponse::from).toList();
    }

    @GetMapping("/{id}")
    public TicketResponse getById(@PathVariable UUID id) {
        return TicketResponse.from(getTicketUseCase.getById(id));
    }

    @PutMapping("/{id}")
    public TicketResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateTicketRequest request) {
        return TicketResponse.from(updateTicketUseCase.updateTicket(id, request.title(), request.description()));
    }

    @PostMapping("/{id}/triage")
    public TicketResponse triage(@PathVariable UUID id) {
        return TicketResponse.from(triageTicketUseCase.triageWithAgent(id));
    }

    @ExceptionHandler(TicketNotFoundException.class)
    public ProblemDetail handleNotFound(TicketNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Ticket Not Found");
        return problem;
    }

    @ExceptionHandler(EmployeeNotFoundException.class)
    public ProblemDetail handleEmployeeNotFound(EmployeeNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Employee Not Found");
        return problem;
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleConflict(IllegalStateException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Invalid Ticket State");
        return problem;
    }
}