package com.example.gestao.suporte.domain.model;


import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Ticket {

    public enum Status {
        OPEN, TRIAGED, RESOLVED
    }

    public enum Priority {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    private final UUID id;
    private final UUID reporterId;
    private String title;
    private String description;
    private Status status;
    private Priority priority;
    private String aiSummary;
    private final Instant createdAt;
    private Instant  updatedAt;

    private Ticket(
            UUID id,
            UUID reporterId,
            String title,
            String description,
            Status status,
            Priority priority,
            String aiSummary,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.reporterId = Objects.requireNonNull(reporterId, "reporterId must not be null");
        this.title = validateText(title, "title");
        this.description = validateText(description, "description");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.priority = Objects.requireNonNull(priority, "priority must not be null");
        this.aiSummary = aiSummary;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }

    public static Ticket create(String title, String description, UUID reporterId) {
        Instant now = Instant.now();
        return new Ticket(
                UUID.randomUUID(),
                reporterId,
                title,
                description,
                Status.OPEN,
                Priority.MEDIUM,
                null,
                now,
                now
        );
    }

    public static Ticket restore(
            UUID id,
            UUID reporterId,
            String title,
            String description,
            Status status,
            Priority priority,
            String aiSummary,
            Instant createdAt,
            Instant updatedAt
    ) {
        return new Ticket(id, reporterId, title, description, status, priority, aiSummary, createdAt, updatedAt);
    }

    public void applyTriage(Priority priority, String summary) {
        if (this.status == Status.RESOLVED) {
            throw new IllegalStateException("Cannot triage a resolved ticket");
        }
        if (summary == null || summary.isBlank()) {
            throw new IllegalArgumentException("aiSummary must not be blank");
        }
        this.priority = Objects.requireNonNull(priority, "priority must not be null");
        this.aiSummary = summary.trim();
        this.status = Status.TRIAGED;
        this.updatedAt = Instant.now();
    }

    public void updateDetails(String title, String description) {
        if (this.status == Status.RESOLVED) {
            throw new IllegalStateException("Cannot update a resolved ticket");
        }
        this.title = validateText(title, "title");
        this.description = validateText(description, "description");
        this.updatedAt = Instant.now();
    }

    private static String validateText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    public UUID getId() { return id; }
    public UUID getReporterId() { return reporterId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Status getStatus() { return status; }
    public Priority getPriority() { return priority; }
    public String getAiSummary() { return aiSummary; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}