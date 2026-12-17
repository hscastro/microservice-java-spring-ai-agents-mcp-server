package com.example.gestao.suporte.infraestructure.mcp;

import com.example.gestao.suporte.domain.model.Employee;
import com.example.gestao.suporte.domain.model.Ticket;
import com.example.gestao.suporte.domain.port.in.CreateEmployeeUseCase;
import com.example.gestao.suporte.domain.port.in.CreateTicketUseCase;
import com.example.gestao.suporte.domain.port.in.GetEmployeeUseCase;
import com.example.gestao.suporte.domain.port.in.GetTicketUseCase;
import com.example.gestao.suporte.domain.port.in.TriageTicketUseCase;
import com.example.gestao.suporte.domain.port.in.UpdateTicketUseCase;
import java.util.List;
import java.util.UUID;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class TicketMcpTools {

    private final CreateTicketUseCase createTicketUseCase;
    private final GetTicketUseCase getTicketUseCase;
    private final TriageTicketUseCase triageTicketUseCase;
    private final UpdateTicketUseCase updateTicketUseCase;
    private final CreateEmployeeUseCase createEmployeeUseCase;
    private final GetEmployeeUseCase getEmployeeUseCase;

    public TicketMcpTools(
            CreateTicketUseCase createTicketUseCase,
            GetTicketUseCase getTicketUseCase,
            TriageTicketUseCase triageTicketUseCase,
            UpdateTicketUseCase updateTicketUseCase,
            CreateEmployeeUseCase createEmployeeUseCase,
            GetEmployeeUseCase getEmployeeUseCase
    ) {
        this.createTicketUseCase = createTicketUseCase;
        this.getTicketUseCase = getTicketUseCase;
        this.triageTicketUseCase = triageTicketUseCase;
        this.updateTicketUseCase = updateTicketUseCase;
        this.createEmployeeUseCase = createEmployeeUseCase;
        this.getEmployeeUseCase = getEmployeeUseCase;
    }

    @Tool(description = "Creates a new support ticket in the system associated with a reporting employee.")
    public TicketSummary createSupportTicket(
            @ToolParam(description = "Short ticket title") String title,
            @ToolParam(description = "Detailed problem description") String description,
            @ToolParam(description = "UUID of the employee opening the ticket") UUID reporterId
    ) {
        Ticket created = createTicketUseCase.createTicket(title, description, reporterId);
        return TicketSummary.from(created);
    }

    @Tool(description = "Lists all support tickets currently stored.")
    public List<TicketSummary> listSupportTickets() {
        return getTicketUseCase.listAll().stream().map(TicketSummary::from).toList();
    }

    @Tool(description = "Runs the AI triage agent on an existing ticket ID.")
    public TicketSummary runTicketTriage(
            @ToolParam(description = "UUID of the ticket to triage") UUID ticketId
    ) {
        Ticket triaged = triageTicketUseCase.triageWithAgent(ticketId);
        return TicketSummary.from(triaged);
    }

    @Tool(description = "Updates the title and description of an existing support ticket.")
    public TicketSummary updateSupportTicket(
            @ToolParam(description = "UUID of the ticket to update") UUID ticketId,
            @ToolParam(description = "Updated ticket title") String title,
            @ToolParam(description = "Updated problem description") String description
    ) {
        Ticket updated = updateTicketUseCase.updateTicket(ticketId, title, description);
        return TicketSummary.from(updated);
    }

    @Tool(description = "Registers a new company employee who can open support tickets.")
    public EmployeeSummary createEmployee(
            @ToolParam(description = "Employee full name") String name,
            @ToolParam(description = "Employee corporate email") String email,
            @ToolParam(description = "Employee department") String department
    ) {
        Employee created = createEmployeeUseCase.createEmployee(name, email, department);
        return EmployeeSummary.from(created);
    }

    @Tool(description = "Lists all company employees registered in the system.")
    public List<EmployeeSummary> listEmployees() {
        return getEmployeeUseCase.listAll().stream().map(EmployeeSummary::from).toList();
    }

    public record TicketSummary(
            UUID id,
            UUID reporterId,
            String title,
            String status,
            String priority,
            String aiSummary
    ) {
        static TicketSummary from(Ticket t) {
            return new TicketSummary(
                    t.getId(),
                    t.getReporterId(),
                    t.getTitle(),
                    t.getStatus().name(),
                    t.getPriority().name(),
                    t.getAiSummary()
            );
        }
    }

    public record EmployeeSummary(
            UUID id,
            String name,
            String email,
            String department,
            boolean active
    ) {
        static EmployeeSummary from(Employee e) {
            return new EmployeeSummary(e.getId(), e.getName(), e.getEmail(), e.getDepartment(), e.isActive());
        }
    }
}
