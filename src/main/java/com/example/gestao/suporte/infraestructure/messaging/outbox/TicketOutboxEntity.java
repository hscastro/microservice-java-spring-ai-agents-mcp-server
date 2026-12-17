package com.example.gestao.suporte.infraestructure.messaging.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ticket_event_outbox")
public class TicketOutboxEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID ticketId;

    @Column(nullable = false)
    private UUID reporterId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 4000)
    private String description;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(nullable = false, length = 20)
    private String priority;

    @Column(length = 1000)
    private String aiSummary;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutboxStatus outboxStatus;

    @Column(nullable = false)
    private int attempts;

    @Column(length = 2000)
    private String lastError;

    protected TicketOutboxEntity() {
    }

    public TicketOutboxEntity(UUID id, UUID ticketId, UUID reporterId, String title, String description,
                              String status, String priority, String aiSummary, Instant createdAt,
                              Instant updatedAt) {
        this.id = id;
        this.ticketId = ticketId;
        this.reporterId = reporterId;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.aiSummary = aiSummary;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.outboxStatus = OutboxStatus.PENDING;
        this.attempts = 0;
    }

    public void markPublished() {
        outboxStatus = OutboxStatus.PUBLISHED;
        lastError = null;
    }

    public void markFailed(String error) {
        outboxStatus = OutboxStatus.PENDING;
        attempts++;
        lastError = error;
    }

    public UUID getId() { return id; }
    public UUID getTicketId() { return ticketId; }
    public UUID getReporterId() { return reporterId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public String getPriority() { return priority; }
    public String getAiSummary() { return aiSummary; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public OutboxStatus getOutboxStatus() { return outboxStatus; }
    public int getAttempts() { return attempts; }
    public String getLastError() { return lastError; }

    public enum OutboxStatus {
        PENDING,
        PUBLISHED
    }
}
