package com.example.gestao.suporte.infraestructure.web.controller;

import com.example.gestao.suporte.domain.exception.EmployeeNotFoundException;
import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.domain.port.in.CreateEmployeeUseCase;
import com.example.gestao.suporte.domain.port.in.GetEmployeeUseCase;
import com.example.gestao.suporte.domain.port.in.UpdateEmployeeUseCase;
import com.example.gestao.suporte.infraestructure.web.dto.CreateEmployeeRequest;
import com.example.gestao.suporte.infraestructure.web.dto.EmployeeResponse;
import com.example.gestao.suporte.infraestructure.web.dto.UpdateEmployeeRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/employees")
public class EmployeeController {

    private final CreateEmployeeUseCase createEmployeeUseCase;
    private final GetEmployeeUseCase getEmployeeUseCase;
    private final UpdateEmployeeUseCase updateEmployeeUseCase;

    public EmployeeController(
            CreateEmployeeUseCase createEmployeeUseCase,
            GetEmployeeUseCase getEmployeeUseCase,
            UpdateEmployeeUseCase updateEmployeeUseCase
    ) {
        this.createEmployeeUseCase = createEmployeeUseCase;
        this.getEmployeeUseCase = getEmployeeUseCase;
        this.updateEmployeeUseCase = updateEmployeeUseCase;
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody CreateEmployeeRequest request) {
        var created = createEmployeeUseCase.createEmployee(
                request.name(),
                request.email(),
                request.department()
        );
        return ResponseEntity
                .created(URI.create("/api/v1/employees/" + created.getId()))
                .body(EmployeeResponse.from(created));
    }

    @GetMapping
    public List<EmployeeResponse> list(@RequestParam(required = false) String name) {
        List<Employee> employees = name == null
                ? getEmployeeUseCase.listAll()
                : getEmployeeUseCase.searchByName(name);
        return employees.stream().map(EmployeeResponse::from).toList();
    }

    @GetMapping("/{id}")
    public EmployeeResponse getById(@PathVariable UUID id) {
        return EmployeeResponse.from(getEmployeeUseCase.getById(id));
    }

    @PutMapping("/{id}")
    public EmployeeResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateEmployeeRequest request
    ) {
        return EmployeeResponse.from(updateEmployeeUseCase.updateEmployee(
                id,
                request.name(),
                request.email(),
                request.department()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "One or more request fields are invalid."
        );
        problem.setTitle("Validation Failed");
        return problem;
    }

    @ExceptionHandler(EmployeeNotFoundException.class)
    public ProblemDetail handleNotFound(EmployeeNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Employee Not Found");
        return problem;
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleConflict(IllegalStateException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Invalid Employee State");
        return problem;
    }
}
