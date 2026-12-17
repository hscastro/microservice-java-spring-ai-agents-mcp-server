package com.example.gestao.suporte.domain.model;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public class Employee {

    private final UUID id;
    private String name;
    private String email;
    private String department;
    private boolean active;
    private final Instant createdAt;
    private Instant updatedAt;

    private Employee(
            UUID id,
            String name,
            String email,
            String department,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = validateText(name, "name");
        this.email = normalizeEmail(email);
        this.department = validateText(department, "department");
        this.active = active;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }

    public static Employee create(String name, String email, String department) {
        Instant now = Instant.now();
        return new Employee(
                UUID.randomUUID(),
                name,
                email,
                department,
                true,
                now,
                now
        );
    }

    public static Employee restore(
            UUID id,
            String name,
            String email,
            String department,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        return new Employee(id, name, email, department, active, createdAt, updatedAt);
    }

    public void deactivate() {
        this.active = false;
        this.updatedAt = Instant.now();
    }

    public void updateDetails(String name, String email, String department) {
        String validatedName = validateText(name, "name");
        String normalizedEmail = normalizeEmail(email);
        String validatedDepartment = validateText(department, "department");

        this.name = validatedName;
        this.email = normalizedEmail;
        this.department = validatedDepartment;
        this.updatedAt = Instant.now();
    }

    private static String validateText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    private static String normalizeEmail(String value) {
        return validateText(value, "email").toLowerCase(Locale.ROOT);
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getDepartment() { return department; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
