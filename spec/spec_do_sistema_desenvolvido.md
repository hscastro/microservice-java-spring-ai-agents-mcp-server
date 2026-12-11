# Spec do Sistema Desenvolvido — Support AI API

## 1. Arquitetura e Organização em Camadas

O projeto `support-ai-api` adota **Arquitetura Hexagonal (Ports & Adapters)** estruturada nos seguintes pacotes sob `com.example.supportai`:

- **`domain`**:
  - `model/Ticket.java`: Entidade de domínio com métodos de fábrica (`create`, `restore`), enums `Status` (`OPEN`, `TRIAGED`, `RESOLVED`) e `Priority` (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`) e regras de negócio `applyTriage(Priority, String)` e `updateDetails(String, String)`.
  - `exception/TicketNotFoundException.java`: Exceção de domínio lançada quando um `UUID` de chamado não é encontrado.
  - `port/in`: `CreateTicketUseCase`, `GetTicketUseCase`, `TriageTicketUseCase`, `UpdateTicketUseCase`.
  - `port/out`: `TicketRepositoryPort`, `KnowledgeBasePort`.
- **`application`**:
  - `service/TicketApplicationService.java`: Implementa os casos de uso, gerencia transações com `@Transactional` e coordena a triagem via `SupportTriageAgent`.
- **`infrastructure`**:
  - `persistence`: `TicketJpaEntity`, `TicketPersistenceMapper`, `SpringDataTicketRepository` e `TicketRepositoryAdapter` sobre banco H2 (`jdbc:h2:mem:supportdb;DB_CLOSE_DELAY=-1`).
  - `web`: `TicketController`, `CreateTicketRequest`, `UpdateTicketRequest`, `TicketResponse` e tratamento de exceções com `ProblemDetail`.
  - `ai`: `SupportTriageAgent` (baseado em `ChatClient`) e `TicketAgentTools` (`@Tool`).
  - `knowledge`: `VectorStoreConfig` (`SimpleVectorStore`), `KnowledgeIngestionRunner` (carga inicial de *runbooks*) e `VectorStoreKnowledgeAdapter` (`similarityThreshold = 0.65`).
  - `mcp`: `TicketMcpTools` expondo operações via `spring-ai-starter-mcp-server-webmvc`.

---

## 2. Modelo de Dados

### Entidade de Domínio (`Ticket`)
- `id` (`UUID`)
- `title` (`String`, obrigatório, não vazio)
- `description` (`String`, obrigatório, não vazio)
- `status` (`Ticket.Status`: `OPEN`, `TRIAGED`, `RESOLVED`)
- `priority` (`Ticket.Priority`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`)
- `aiSummary` (`String`, opcional até a triagem)
- `createdAt` (`Instant`)
- `updatedAt` (`Instant`)

### Tabela Relacional (`TICKETS` no H2)
- `id` (`UUID`, chave primária)
- `title` (`VARCHAR`, não nulo)
- `description` (`VARCHAR(4000)`, não nulo)
- `status` (`VARCHAR`, não nulo)
- `priority` (`VARCHAR`, não nulo)
- `ai_summary` (`VARCHAR(1000)`, anulável)
- `created_at` (`TIMESTAMP`, não nulo, não atualizável)
- `updated_at` (`TIMESTAMP`, não nulo)

---

## 3. Contratos de Interface

### 3.1 Endpoints REST (`/api/v1/tickets`)
- `POST /api/v1/tickets`: Recebe `CreateTicketRequest` (`title`, `description`). Retorna `201 Created` com header `Location` e corpo `TicketResponse` (`status = OPEN`, `priority = MEDIUM`). Retorna `400 Bad Request` em falha de validação.
- `GET /api/v1/tickets`: Retorna `200 OK` com lista de `TicketResponse`.
- `GET /api/v1/tickets/{id}`: Retorna `200 OK` com `TicketResponse` ou `404 Not Found` (`ProblemDetail` `"Ticket Not Found"`).
- `PUT /api/v1/tickets/{id}`: Recebe `UpdateTicketRequest` (`title`, `description`). Atualiza `title`, `description` e `updatedAt` (preservando `createdAt`), retornando `200 OK` com `TicketResponse`, `400 Bad Request` em falha de validação, `404 Not Found` (`ProblemDetail` `"Ticket Not Found"`) ou `409 Conflict` (`ProblemDetail` `"Invalid Ticket State"`) se o chamado estiver `RESOLVED`.
- `POST /api/v1/tickets/{id}/triage`: Aciona `triageWithAgent(id)`. Retorna `200 OK` com `TicketResponse` atualizado (`status = TRIAGED`), `404 Not Found` se inexistente ou `409 Conflict` (`ProblemDetail` `"Invalid Ticket State"`) se o chamado estiver `RESOLVED`.

### 3.2 Agent Tools (`TicketAgentTools`) e RAG (`KnowledgeBasePort`)
- `getTicketDetails(UUID ticketId)`: Consulta os dados atuais do chamado via `GetTicketUseCase`.
- `searchRunbooks(String query)`: Busca até `3` trechos relevantes em `KnowledgeBasePort` (`runbook-payments.md`, `runbook-sso.md`, `sla-policy.md`).
- `saveTicketTriage(UUID ticketId, Ticket.Priority priority, String summary)`: Persiste a decisão por meio de `TriageTicketUseCase.applyTriageDecision(...)`.

### 3.3 Ferramentas MCP (`TicketMcpTools`)
- `createSupportTicket(String title, String description)` -> `TicketSummary`
- `listSupportTickets()` -> `List<TicketSummary>`
- `runTicketTriage(UUID ticketId)` -> `TicketSummary`
- `updateSupportTicket(UUID ticketId, String title, String description)` -> `TicketSummary`

---

## 4. Critérios de Aceitação e Verificação

- **Criação e Leitura:** Chamados criados via REST ou MCP são persistidos no H2 com status inicial `OPEN` e consultáveis por ID ou listagem geral.
- **Triagem Assistida por RAG:** A triagem consulta o chamado e os *runbooks* relevantes, atualizando `priority`, `aiSummary` e `status = TRIAGED`, e bloqueia triagens em chamados `RESOLVED`.
- **Qualidade e Cobertura:** A execução de `mvn clean verify` executa os testes unitários e valida os limites do JaCoCo (`LINE >= 0.90` e `BRANCH >= 0.85`).