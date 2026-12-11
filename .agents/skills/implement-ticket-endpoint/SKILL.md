---
name: implement-ticket-endpoint
description: >-
  Guides the implementation of new REST and MCP ticket endpoints in the Support AI API
  following Hexagonal Architecture, domain invariants, validation, ProblemDetail error handling,
  and JaCoCo coverage rules. Use this skill when asked to create or update a ticket endpoint
  (such as ticket registration RF-01 or updating a ticket record PUT /api/v1/tickets/{id}).
---

# Implement Ticket Endpoint (Support AI API)

Use this runbook whenever implementing a new ticket endpoint or extending ticket lifecycle operations in `com.example.gestao.suporte`.

> **Note on package naming**: Existing infrastructure packages in this repository use `com.example.gestao.suporte.infraestructure.*`. Match the existing package names when adding new classes.

## Reference Baseline (`RF-01` & Domain Invariants)

Every ticket record follows the domain model in `Ticket.java`:
- **Creation (`RF-01`)**: Accepts `title` (`@NotBlank @Size(max = 200)`) and `description` (`@NotBlank @Size(max = 4000)`), initializing:
  - `id`: generated `UUID`
  - `status`: `Ticket.Status.OPEN`
  - `priority`: `Ticket.Priority.MEDIUM`
  - `aiSummary`: `null`
  - `createdAt`, `updatedAt`: `Instant.now()`
- **Update ("Atualizar Registro de Chamado")**:
  - Updates `title` and `description` (trimmed and non-blank via `validateText`), preserving `id` and `createdAt`, and refreshing `updatedAt = Instant.now()`.
  - Rejects modifications on `Ticket.Status.RESOLVED` tickets with `IllegalStateException` (mapped to HTTP `409 Conflict` via `ProblemDetail`).

---

## Step-by-Step Implementation Procedure

### 1. Review Requirements and Contracts
Read before modifying code:
- [docs/especifica_o_t_cnica_de_requisitos_trs.md](../../../docs/especifica_o_t_cnica_de_requisitos_trs.md)
- [spec/spec_do_sistema_desenvolvido.md](../../../spec/spec_do_sistema_desenvolvido.md)
- [docs/plan.md](../../../docs/plan.md)

### 2. Domain Layer (`domain/` — Strict Isolation `RNF-01`)
**Constraint**: Never import `org.springframework.*`, `jakarta.persistence.*`, or `org.springframework.ai.*` inside `domain/`.

1. **Domain Model** (`src/main/java/com/example/gestao/suporte/domain/model/Ticket.java`):
   - Keep constructors private; expose explicit factory or behavior methods.
   - For updating a ticket record, add a domain method (e.g., `updateDetails(String title, String description)`):
     - Guard against `Status.RESOLVED` with `IllegalStateException("Cannot update a resolved ticket")`.
     - Validate `title` and `description` with `validateText(...)`.
     - Update `this.updatedAt = Instant.now()`.
2. **Input Port** (`src/main/java/com/example/gestao/suporte/domain/port/in/`):
   - Create a dedicated use case interface (e.g., `UpdateTicketUseCase.java`):
     ```java
     public interface UpdateTicketUseCase {
         Ticket updateTicket(UUID id, String title, String description);
     }
     ```
3. **Output Port** (`src/main/java/com/example/gestao/suporte/domain/port/out/`):
   - Reuse `TicketRepositoryPort` (`findById`, `save`, `findAll`) unless a new query contract is required.

### 3. Application Layer (`application/` — `RNF-02`)
In `src/main/java/com/example/gestao/suporte/application/service/TicketApplicationService.java`:
- Implement the new `*UseCase` interface.
- Annotate DB write methods with `@Transactional` (and read-only queries with `@Transactional(readOnly = true)`).
- Never execute LLM / `SupportTriageAgent` calls inside an open `@Transactional` database method.
- For ticket updates:
  ```java
  @Override
  @Transactional
  public Ticket updateTicket(UUID id, String title, String description) {
      Ticket ticket = getById(id);
      ticket.updateDetails(title, description);
      return ticketRepository.save(ticket);
  }
  ```

### 4. Persistence Layer (`infraestructure/persistence/`)
Verify that `TicketJpaEntity` and `TicketPersistenceMapper` support the operation:
- `createdAt` is marked `@Column(nullable = false, updatable = false)`.
- `updatedAt` is mutable (`@Column(nullable = false)`).
- `TicketPersistenceMapper.toEntity(ticket)` maps all fields (`id`, `title`, `description`, `status`, `priority`, `aiSummary`, `createdAt`, `updatedAt`).

### 5. Web Layer (`infraestructure/web/` — `RF-05`)
1. **Request DTO** (`src/main/java/com/example/gestao/suporte/infraestructure/web/dto/`):
   - Use a Java `record` with Bean Validation matching `CreateTicketRequest`:
     ```java
     public record UpdateTicketRequest(
             @NotBlank @Size(max = 200) String title,
             @NotBlank @Size(max = 4000) String description
     ) {}
     ```
2. **Controller** (`src/main/java/com/example/gestao/suporte/infraestructure/web/controller/TicketController.java`):
   - Inject the new `*UseCase` via constructor.
   - Add the endpoint under `/api/v1/tickets` (e.g., `@PutMapping("/{id}")`) with `@Valid @RequestBody`.
   - Return `TicketResponse.from(...)`:
     - `201 Created` + `Location` header for creation (`POST`).
     - `200 OK` for updates (`PUT` / `PATCH`) and queries (`GET`).
   - Rely on existing `@ExceptionHandler` methods for RFC 7807 `ProblemDetail`:
     - `TicketNotFoundException` -> `404 Not Found` (`"Ticket Not Found"`)
     - `IllegalStateException` -> `409 Conflict` (`"Invalid Ticket State"`)

### 6. MCP Tools Layer (`infraestructure/mcp/` — `RF-06`, Optional)
If the operation should also be exposed to MCP clients, add a `@Tool` method in `TicketMcpTools.java` delegating to the `*UseCase` and returning `TicketSummary.from(...)`.

### 7. Automated Tests (`src/test/` — `RNF-05`)
Add unit tests covering all new branches and error paths:
1. **Domain** (`TicketTest.java`): valid update, `updatedAt >= createdAt`, blank/null `title` & `description` rejection, and `IllegalStateException` on `RESOLVED` tickets.
2. **Application** (`TicketApplicationServiceTest.java`): successful update + persistence via `ticketRepository.save(...)`, and `TicketNotFoundException` when ID does not exist.
3. **Web Controller** (`TicketControllerTest.java`): `MockMvc` standalone setup verifying `200 OK` JSON response, `400 Bad Request` on invalid payload, `404 Not Found` (`ProblemDetail`), and `409 Conflict` (`ProblemDetail`).

### 8. Documentation Sync
Update project docs if a new endpoint or requirement was added:
- `docs/especifica_o_t_cnica_de_requisitos_trs.md`
- `spec/spec_do_sistema_desenvolvido.md`
- `README.md`

---

## Validation

Run both checks after every implementation:

1. **Domain Isolation (`RNF-01`)** — must return zero matches:
   ```bash
   grep -rn "org\.springframework\|jakarta\.persistence\|org\.springframework\.ai" src/main/java/com/example/gestao/suporte/domain/
   ```
2. **Full Build, Unit Tests & JaCoCo Gate (`LINE >= 0.90`, `BRANCH >= 0.85`)**:
   ```bash
   ./mvnw clean verify
   ```
