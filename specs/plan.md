# Plano de Novas Atividades — Support AI API

Este plano consolida as próximas atividades de evolução da **Support AI API**, elaborado a partir da [Especificação Técnica de Requisitos (TRS)](especifica_o_t_cnica_de_requisitos_trs.md) e da [Spec do Sistema Desenvolvido](spec_do_sistema_desenvolvido.md), considerando o estado atual do código em `com.example.gestao.suporte`.

---

## 1. Diagnóstico Atual (TRS & Spec vs. Código)

| Requisito / Área | Estado Atual | Observações |
| :--- | :--- | :--- |
| **RF-01** Criação de Chamado | Implementado | `Ticket.create(title, description)` inicializa `status = OPEN`, `priority = MEDIUM`, `aiSummary = null`, `createdAt` e `updatedAt`; exposto em `POST /api/v1/tickets` e MCP `createSupportTicket`. |
| **RF-02** Consulta e Listagem | Implementado | `GET /api/v1/tickets` e `GET /api/v1/tickets/{id}`, além de MCP `listSupportTickets`. |
| **RF-03** Consulta RAG | Implementado | `VectorStoreKnowledgeAdapter` (`SimpleVectorStore`, `similarityThreshold = 0.65`, `topK = 3`). |
| **RF-04** Triagem Autônoma | Implementado | `SupportTriageAgent` + `TicketAgentTools` + `POST /api/v1/tickets/{id}/triage` + MCP `runTicketTriage`. |
| **RF-05** API REST | Parcial | Implementados `POST /`, `GET /`, `GET /{id}`, `PUT /{id}` e `POST /{id}/triage`; falta apenas **resolução** (`PATCH /api/v1/tickets/{id}/resolve`). |
| **RF-06** MCP Server | Implementado | Tools `createSupportTicket`, `listSupportTickets`, `runTicketTriage` e `updateSupportTicket` via `spring-ai-starter-mcp-server-webmvc`. |
| **RF-07** Atualização de Chamado | Implementado | `Ticket.updateDetails(title, description)`, `UpdateTicketUseCase`, `PUT /api/v1/tickets/{id}` e MCP `updateSupportTicket`. |
| **RF-09** Vínculo do Colaborador ao Chamado | Implementado | Chamados exigem `reporterId` de colaborador existente e ativo; cadastro, listagem e consulta por ID de colaboradores já estão disponíveis. |
| **RF-11** Gerenciamento de Colaboradores | Implementado | Cadastro, listagem, busca por ID e nome, e atualização dos dados cadastrais disponíveis na API REST. |
| **RNF-01** Isolamento do Domínio | Atendido | `domain/` sem dependências de Spring, JPA ou Spring AI. |
| **RNF-05** Cobertura JaCoCo | Configurado | Exige `LINE >= 0.90` e `BRANCH >= 0.85` em `mvn clean verify`. |

### Divergências Identificadas entre Documentação e Código
1. **Pacote base na Spec**: [spec_do_sistema_desenvolvido.md](spec_do_sistema_desenvolvido.md) referencia `com.example.supportai`, enquanto o código utiliza `com.example.gestao.suporte` (com o pacote `infraestructure`).
2. **Exclusão JaCoCo no `../pom.xml`**: `jacoco-maven-plugin` exclui `**/SupportAiApplication.class`, enquanto a classe principal real é `DemoGestaoSuporteApplication.class`.
3. **Perfil ativo em `application.yaml`**: `spring.profiles.active: test` está definido como padrão no `application.yaml`, o que desativa a ingestão RAG (`app.knowledge.ingestion.enabled: false`) caso nenhum perfil seja informado explicitamente.

---

## 2. Backlog Priorizado de Novas Atividades

### Atividade 1 — Skill de Implementação de Endpoints (Concluída)
- **Objetivo**: Padronizar a criação e evolução de endpoints da Support AI API por meio de uma Workspace Skill em `../.agents/skills/implement-ticket-endpoint/SKILL.md`.
- **Escopo**:
  - Cobrir o padrão completo da Arquitetura Hexagonal (`domain` → `application` → `infraestructure/web` → `infraestructure/persistence` → `infraestructure/mcp` → testes e JaCoCo).
  - Documentar o contrato de registro de chamado (`RF-01`: `title`, `description`, `status = OPEN`, `priority = MEDIUM`, `aiSummary = null`, `createdAt`, `updatedAt`) e o guia passo a passo para o novo endpoint **Atualizar Registro de Chamado**.

### Atividade 2 — Novo Endpoint: Atualizar Registro de Chamado (`RF-07` / extensão de `RF-05`) (Concluída)
- **Objetivo**: Permitir atualizar `title` e `description` de um chamado existente mantendo as invariantes de domínio e atualizando `updatedAt`.
- **Camadas impactadas**:
  - **Domínio (`domain`)**:
    - Adicionar método de domínio `Ticket.updateDetails(String title, String description)` validando textos não vazios/em branco (`validateText`), bloqueando alteração quando `status == Status.RESOLVED` (`IllegalStateException`) e atualizando `updatedAt = Instant.now()` sem alterar `id` nem `createdAt`.
    - Criar porta de entrada `UpdateTicketUseCase` em `domain/port/in/UpdateTicketUseCase.java`.
  - **Aplicação (`application`)**:
    - Implementar `UpdateTicketUseCase` em `TicketApplicationService` com `@Transactional` (`RNF-02`), buscando o ticket via `getById(id)` e salvando via `TicketRepositoryPort`.
  - **Infraestrutura Web (`infraestructure/web`)**:
    - Criar DTO `UpdateTicketRequest` (`@NotBlank @Size(max = 200) String title`, `@NotBlank @Size(max = 4000) String description`).
    - Adicionar `@PutMapping("/{id}")` em `TicketController` retornando `200 OK` com `TicketResponse`, `400 Bad Request` em falha de validação, `404 Not Found` (`TicketNotFoundException`) e `409 Conflict` (`IllegalStateException`) no formato `ProblemDetail`.
  - **Infraestrutura MCP (`infraestructure/mcp`)** *(opcional)*:
    - Expor `@Tool updateSupportTicket(UUID ticketId, String title, String description)` em `TicketMcpTools`.
  - **Testes (`../src/test`)**:
    - Cobrir todos os cenários em `TicketTest`, `TicketApplicationServiceTest` e `TicketControllerTest`, mantendo cobertura JaCoCo (`LINE >= 0.90`, `BRANCH >= 0.85`).

### Atividade 3 — Novo Endpoint: Resolução de Chamado (`RF-08`) (Prioridade Média)
- **Objetivo**: Completar o ciclo de vida previsto em `Ticket.Status` (`OPEN` → `TRIAGED` → `RESOLVED`), já que `Ticket.applyTriage(...)` já valida o bloqueio para chamados `RESOLVED`.
- **Camadas impactadas**:
  - `Ticket.resolve()` no domínio (impedindo resolução duplicada ou definindo regra idempotente + atualizando `updatedAt`).
  - `ResolveTicketUseCase` em `domain/port/in/`.
  - Implementação em `TicketApplicationService` (`@Transactional`).
  - Endpoint `PATCH /api/v1/tickets/{id}/resolve` em `TicketController` (+ `@Tool resolveSupportTicket` no MCP, se aplicável).
  - Testes unitários completos.

### Atividade 4 — Busca Filtrada e Paginação de Chamados (Prioridade Média)
- **Objetivo**: Evoluir `GET /api/v1/tickets` para suportar filtros opcionais por `status` (`OPEN`, `TRIAGED`, `RESOLVED`) e `priority` (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`), evitando listagens sem limite em cenários de crescimento de dados.
- **Camadas impactadas**: `GetTicketUseCase`, `TicketRepositoryPort`, `SpringDataTicketRepository`, `TicketRepositoryAdapter`, `TicketController`.

### Atividade 5 — Saneamento Técnico de Build, Configuração e Docs (Prioridade Baixa)
- **Objetivo**: Eliminar inconsistências entre TRS, Spec, `../pom.xml` e `application.yaml`:
  - Atualizar `../pom.xml` (`jacoco-maven-plugin`) trocando `**/SupportAiApplication.class` por `**/DemoGestaoSuporteApplication.class`.
  - Alinhar [spec_do_sistema_desenvolvido.md](spec_do_sistema_desenvolvido.md) ao pacote real `com.example.gestao.suporte` e registrar novos requisitos (`RF-07`, `RF-08`) no TRS.
  - Revisar `spring.profiles.active: test` em `../src/main/resources/application.yaml` (mover ativação do perfil `test` para `@ActiveProfiles("test")` / configuração de execução de testes, mantendo `default` pronto para execução local com `OPENAI_API_KEY`).

### Atividade 6 — Relacionar Chamado ao Colaborador Responsável pela Abertura (`RF-09`) (Prioridade Alta)
- **Objetivo**: Associar obrigatoriamente cada chamado criado a um colaborador (funcionário) da empresa, identificando o responsável pela abertura do ticket desde o domínio até a persistência, API REST e MCP.
- **Skill de implementação**: `../.agents/skills/implement-ticket-employee-link/SKILL.md`.
- **Camadas impactadas**:
  - **Domínio (`domain`)** (`RNF-01`):
    - Criar entidade de domínio `Employee` (`id: UUID`, `name`, `email`, `department`, `active`, `createdAt`, `updatedAt`), exceção `EmployeeNotFoundException`, porta de saída `EmployeeRepositoryPort` e portas de entrada (`CreateEmployeeUseCase`, `GetEmployeeUseCase`).
    - Evoluir `Ticket` para incluir `reporterId` (`UUID` obrigatório na fábrica `Ticket.create(title, description, reporterId)` e restaurado em `Ticket.restore(...)`), garantindo que todo chamado possua responsável pela abertura válido.
    - Atualizar `CreateTicketUseCase.createTicket(String title, String description, UUID reporterId)`.
  - **Aplicação (`application`)** (`RNF-02`):
    - Implementar casos de uso de colaborador em `EmployeeApplicationService` com `@Transactional`.
    - Em `TicketApplicationService.createTicket(...)`, validar existência e status ativo do colaborador via `EmployeeRepositoryPort` antes de criar e persistir o chamado (`EmployeeNotFoundException` se inexistente; `IllegalStateException` se inativo).
  - **Infraestrutura de Persistência (`infraestructure/persistence`)**:
    - Criar `EmployeeJpaEntity` (tabela `employees`), `SpringDataEmployeeRepository`, `EmployeePersistenceMapper` e `EmployeeRepositoryAdapter`.
    - Adicionar coluna/relacionamento `reporter_id` (`nullable = false`, FK para `employees(id)`) em `TicketJpaEntity` e atualizar `TicketPersistenceMapper` e `TicketRepositoryAdapter`.
  - **Infraestrutura Web (`infraestructure/web`)** (`RF-05`):
    - Criar `EmployeeController` (`/api/v1/employees`) com `CreateEmployeeRequest` e `EmployeeResponse`.
    - Atualizar `CreateTicketRequest` (`@NotNull UUID reporterId`), `TicketResponse` (expondo `reporterId`) e adicionar tratamento `ProblemDetail` (`404 Not Found`) para `EmployeeNotFoundException` em `TicketController`.
  - **Infraestrutura MCP (`infraestructure/mcp`)** (`RF-06`, *opcional*):
    - Atualizar `createSupportTicket` e `TicketSummary` em `TicketMcpTools` para receber/expor `reporterId`.
  - **Testes (`../src/test`)** (`RNF-05`):
    - Adicionar testes em `EmployeeTest`, `TicketTest`, `EmployeeApplicationServiceTest`, `TicketApplicationServiceTest`, `EmployeeControllerTest`, `TicketControllerTest`, `TicketPersistenceMapperTest` e `TicketMcpToolsTest`, mantendo cobertura JaCoCo (`LINE >= 0.90`, `BRANCH >= 0.85`).

### Atividade 7 — Publicar Chamados em Tópico Apache Kafka (`RF-10`)
- **Objetivo**: Como requisito funcional, permitir que a API publique mensagens com os dados do chamado em um tópico Apache Kafka.
- **Skill de implementação**: `../.agents/skills/implement-ticket-kafka/SKILL.md`.
- **Escopo**:
  - Adicionar um container Kafka à configuração Docker do projeto para execução local.
  - Adicionar um container de Schema Registry e configurar sua integração com o Kafka.
  - Criar um schema Avro para representar os dados do chamado, incluindo identificador, responsável, título, descrição, status, prioridade, resumo da triagem e datas de criação e atualização.
  - Implementar a publicação das mensagens no tópico Kafka e definir/configurar o evento que dispara a publicação e o nome do tópico.
  - Cobrir a serialização Avro, a publicação e os cenários de falha com testes automatizados.
- **Contrato definido**:
  - Evento: `TicketChangedEvent`.
  - Tópico: `support.tickets.events`.
  - Chave: `ticket.id` em UUID string.
  - Subject: `support.tickets.events-value`.
  - Compatibilidade: `BACKWARD`.
- **Implementação**:
  - Kafka e Schema Registry configurados no Docker Compose.
  - Schema Avro em `src/main/avro/ticket-changed-event.avsc`.
  - Publicação assíncrona por outbox após criação, atualização e triagem.

### Atividade 8 — Gerenciar Dados de Colaboradores (`RF-11`) (Concluída)
- **Objetivo**: Completar as operações REST de colaboradores com busca por nome e edição dos dados cadastrais, mantendo o cadastro, a listagem e a consulta por ID existentes.
- **Task detalhada**: [task-gerenciamento-colaboradores.md](task-gerenciamento-colaboradores.md).
- **Contrato REST proposto**:
  - `POST /api/v1/employees`: cadastrar colaborador (já implementado).
  - `GET /api/v1/employees/{id}`: buscar por ID (já implementado).
  - `GET /api/v1/employees?name={name}`: buscar por nome; sem `name`, manter a listagem atual.
  - `PUT /api/v1/employees/{id}`: editar nome, e-mail e departamento.
- **Regras**:
  - A busca por nome deve ignorar maiúsculas/minúsculas e aceitar correspondência parcial, após remover espaços excedentes da consulta.
  - A atualização valida os campos e preserva `id`, `createdAt` e `active`, atualizando `updatedAt`.
  - O e-mail continua único; duplicidade retorna `409 Conflict`, colaborador inexistente retorna `404 Not Found` e entrada inválida retorna `400 Bad Request`, com `ProblemDetail`.
- **Camadas impactadas**: domínio (`Employee.updateDetails`), portas de entrada e saída, `EmployeeApplicationService`, repositório JPA/adaptador, `EmployeeController` e DTOs de atualização.
- **Testes**: domínio, aplicação, persistência e controller, incluindo busca sem resultados, nome parcial sem distinção de caixa, atualização válida, validação, e-mail duplicado e ID inexistente; manter as metas JaCoCo existentes.
- **Implementação**: busca parcial normalizada, `PUT /api/v1/employees/{id}`, unicidade do e-mail excluindo o colaborador atual, erros REST e documentação atualizados.

---

## 3. Critérios de Aceitação e Verificação

1. **Isolamento Hexagonal (`RNF-01`)**: Nenhum import de `org.springframework.*`, `jakarta.persistence.*` ou `org.springframework.ai.*` dentro de `../src/main/java/com/example/gestao/suporte/domain`.
2. **Integridade Transacional (`RNF-02`)**: Escritas anotadas com `@Transactional`; chamadas ao LLM fora de transações de banco.
3. **Qualidade e Cobertura (`RNF-05`)**: Execução de `./mvnw clean verify` com 100% dos testes passando e métricas JaCoCo `LINE >= 0.90` e `BRANCH >= 0.85`.
4. **Atualização Documental**: Toda entrega de novo endpoint deve atualizar o TRS (`especifica_o_t_cnica_de_requisitos_trs.md`), a Spec (`spec_do_sistema_desenvolvido.md`) e o `../README.md`.
