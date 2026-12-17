package com.example.gestao.suporte.infraestructure.persistence.entity;

import com.example.gestao.suporte.domain.model.Ticket;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;


@Entity
@Table(name = "tickets")
public class TicketJpaEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false, updatable = false)
    private EmployeeJpaEntity reporter;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 4000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Ticket.Status status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Ticket.Priority priority;

    @Column(length = 1000)
    private String aiSummary;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected TicketJpaEntity() {}

    public TicketJpaEntity(
            UUID id,
            EmployeeJpaEntity reporter,
            String title,
            String description,
            Ticket.Status status,
            Ticket.Priority priority,
            String aiSummary,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.reporter = reporter;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.aiSummary = aiSummary;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public EmployeeJpaEntity getReporter() { return reporter; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Ticket.Status getStatus() { return status; }
    public Ticket.Priority getPriority() { return priority; }
    public String getAiSummary() { return aiSummary; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
