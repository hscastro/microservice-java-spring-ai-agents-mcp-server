# Spec do Sistema Desenvolvido — Support AI API

## 1. Arquitetura e Organização em Camadas

O projeto `support-ai-api` adota **Arquitetura Hexagonal (Ports & Adapters)** estruturada nos seguintes pacotes sob `com.example.supportai`:

- **`domain`**:
  - `model/Ticket.java`: Entidade de domínio com métodos de fábrica (`create`, `restore`), enums `Status` (`OPEN`, `TRIAGED`, `RESOLVED`) e `Priority` (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`) e regras de negócio `applyTriage(Priority, String)` e `updateDetails(String, String)`.
  - `model/Employee.java`: Entidade de colaborador com validação e normalização dos dados cadastrais, desativação e atualização de nome, e-mail e departamento.
  - `exception/TicketNotFoundException.java`: Exceção de domínio lançada quando um `UUID` de chamado não é encontrado.
  - `port/in`: casos de uso de chamados e colaboradores, incluindo consulta por nome e atualização cadastral.
  - `port/out`: `TicketRepositoryPort`, `EmployeeRepositoryPort`, `KnowledgeBasePort`.
- **`application`**:
  - `service/TicketApplicationService.java`: Implementa os casos de uso, gerencia transações com `@Transactional` e coordena a triagem via `SupportTriageAgent`.
- **`infrastructure`**:
  - `persistence`: entidades, mappers, repositórios Spring Data e adapters de tickets e colaboradores sobre H2 (`jdbc:h2:mem:supportdb;DB_CLOSE_DELAY=-1`).
  - `web`: `TicketController`, `EmployeeController`, DTOs de criação/atualização/resposta e tratamento de exceções com `ProblemDetail`.
  - `ai`: `SupportTriageAgent` (baseado em `ChatClient`) e `TicketAgentTools` (`@Tool`).
  - `knowledge`: `VectorStoreConfig` (`SimpleVectorStore`), `KnowledgeIngestionRunner` (carga inicial de *runbooks*) e `VectorStoreKnowledgeAdapter` (`similarityThreshold = 0.65`).
  - `mcp`: `TicketMcpTools` expondo operações via `spring-ai-starter-mcp-server-webmvc`.

---

## 2. Modelo de Dados

### Entidade de Domínio (`Ticket`)
- `id` (`UUID`)
- `reporterId` (`UUID`, obrigatório; identifica colaborador existente e ativo que abriu o chamado)
- `title` (`String`, obrigatório, não vazio)
- `description` (`String`, obrigatório, não vazio)
- `status` (`Ticket.Status`: `OPEN`, `TRIAGED`, `RESOLVED`)
- `priority` (`Ticket.Priority`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`)
- `aiSummary` (`String`, opcional até a triagem)
- `createdAt` (`Instant`)
- `updatedAt` (`Instant`)

### Tabela Relacional (`TICKETS` no H2)
- `id` (`UUID`, chave primária)
- `reporter_id` (`UUID`, FK não nula para `employees.id`)
- `title` (`VARCHAR`, não nulo)
- `description` (`VARCHAR(4000)`, não nulo)
- `status` (`VARCHAR`, não nulo)
- `priority` (`VARCHAR`, não nulo)
- `ai_summary` (`VARCHAR(1000)`, anulável)
- `created_at` (`TIMESTAMP`, não nulo, não atualizável)
- `updated_at` (`TIMESTAMP`, não nulo)

### Entidade de Domínio (`Employee`)
- `id` (`UUID`)
- `name`, `email`, `department` (obrigatórios e não vazios; e-mail normalizado)
- `active` (`boolean`)
- `createdAt` e `updatedAt` (`Instant`)

### Tabela Relacional (`employees` no H2)
- `id` (`UUID`, chave primária)
- `name` (`VARCHAR(150)`, não nulo)
- `email` (`VARCHAR(200)`, não nulo e único)
- `department` (`VARCHAR(100)`, não nulo)
- `active` (`boolean`, não nulo)
- `created_at` (`TIMESTAMP`, não nulo e não atualizável)
- `updated_at` (`TIMESTAMP`, não nulo)

---

## 3. Contratos de Interface

### 3.1 Endpoints REST (`/api/v1/employees`)
- `POST /api/v1/employees`: Recebe `name`, `email` e `department`; cria colaborador ativo e retorna `201 Created`, `Location` e `EmployeeResponse`. Retorna `400 Bad Request` para dados inválidos e `409 Conflict` se o e-mail já estiver cadastrado.
- `GET /api/v1/employees`: Retorna `200 OK` com todos os colaboradores; aceita `name` opcional para busca parcial sem distinção entre maiúsculas/minúsculas.
- `GET /api/v1/employees/{id}`: Retorna `200 OK` com `EmployeeResponse` ou `404 Not Found` (`ProblemDetail` `"Employee Not Found"`).
- `PUT /api/v1/employees/{id}`: Recebe `name`, `email` e `department`; retorna `200 OK` com os dados atualizados, `400 Bad Request` para dados inválidos, `404 Not Found` para ID inexistente ou `409 Conflict` para e-mail já cadastrado. Preserva `id`, `createdAt` e `active`, atualizando `updatedAt`.

### 3.2 Endpoints REST (`/api/v1/tickets`)
- `POST /api/v1/tickets`: Recebe `CreateTicketRequest` (`title`, `description`, `reporterId`). Retorna `201 Created` com header `Location` e corpo `TicketResponse` (`status = OPEN`, `priority = MEDIUM`). Retorna `400 Bad Request` em falha de validação, `404 Not Found` se o colaborador não existir ou `409 Conflict` se estiver inativo.
- `GET /api/v1/tickets`: Retorna `200 OK` com lista de `TicketResponse`.
- `GET /api/v1/tickets/{id}`: Retorna `200 OK` com `TicketResponse` ou `404 Not Found` (`ProblemDetail` `"Ticket Not Found"`).
- `PUT /api/v1/tickets/{id}`: Recebe `UpdateTicketRequest` (`title`, `description`). Atualiza `title`, `description` e `updatedAt` (preservando `createdAt`), retornando `200 OK` com `TicketResponse`, `400 Bad Request` em falha de validação, `404 Not Found` (`ProblemDetail` `"Ticket Not Found"`) ou `409 Conflict` (`ProblemDetail` `"Invalid Ticket State"`) se o chamado estiver `RESOLVED`.
- `POST /api/v1/tickets/{id}/triage`: Aciona `triageWithAgent(id)`. Retorna `200 OK` com `TicketResponse` atualizado (`status = TRIAGED`), `404 Not Found` se inexistente ou `409 Conflict` (`ProblemDetail` `"Invalid Ticket State"`) se o chamado estiver `RESOLVED`.

### 3.3 Agent Tools (`TicketAgentTools`) e RAG (`KnowledgeBasePort`)
- `getTicketDetails(UUID ticketId)`: Consulta os dados atuais do chamado via `GetTicketUseCase`.
- `searchRunbooks(String query)`: Busca até `3` trechos relevantes em `KnowledgeBasePort` (`runbook-payments.md`, `runbook-sso.md`, `sla-policy.md`).
- `saveTicketTriage(UUID ticketId, Ticket.Priority priority, String summary)`: Persiste a decisão por meio de `TriageTicketUseCase.applyTriageDecision(...)`.

### 3.4 Ferramentas MCP (`TicketMcpTools`)
- `createSupportTicket(String title, String description)` -> `TicketSummary`
- `listSupportTickets()` -> `List<TicketSummary>`
- `runTicketTriage(UUID ticketId)` -> `TicketSummary`
- `updateSupportTicket(UUID ticketId, String title, String description)` -> `TicketSummary`

### 3.5 Modelo e persistência de Colaborador
- `Employee` possui `id`, `name`, `email`, `department`, `active`, `createdAt` e `updatedAt`.
- A tabela `employees` mantém o e-mail único; a busca por nome usa correspondência parcial sem distinção entre caixa.
- A atualização altera apenas nome, e-mail e departamento, preservando `id`, `active` e `createdAt`.

---

## 4. Publicação de Eventos Kafka

- Tópico: `support.tickets.events`.
- Contrato: `src/main/avro/ticket-changed-event.avsc`, record `TicketChangedEvent`.
- Subject: `support.tickets.events-value`, compatibilidade inicial `BACKWARD`.
- Chave da mensagem: `ticket.id` em formato UUID string.
- Gatilhos: criação, atualização e aplicação da decisão de triagem.
- Consistência: a entrada é gravada na tabela `ticket_event_outbox` na mesma transação do chamado e enviada por um scheduler após o commit.
- Falha: o evento mantém a última exceção e o número de tentativas; a publicação não torna o resultado HTTP de uma operação como publicado.
- Ambiente local: Kafka em `localhost:9092` e Schema Registry em `localhost:8081`.

---

## 5. Critérios de Aceitação e Verificação

- **Criação e Leitura:** Chamados criados via REST ou MCP são persistidos no H2 com status inicial `OPEN` e consultáveis por ID ou listagem geral.
- **Gerenciamento de Colaboradores:** Colaboradores podem ser cadastrados, listados, consultados por ID, buscados por nome e atualizados; validação, inexistência e e-mail duplicado retornam `400`, `404` e `409`, respectivamente.
- **Triagem Assistida por RAG:** A triagem consulta o chamado e os *runbooks* relevantes, atualizando `priority`, `aiSummary` e `status = TRIAGED`, e bloqueia triagens em chamados `RESOLVED`.
- **Qualidade e Cobertura:** A execução de `mvn clean verify` executa os testes unitários e valida os limites do JaCoCo (`LINE >= 0.90` e `BRANCH >= 0.85`).