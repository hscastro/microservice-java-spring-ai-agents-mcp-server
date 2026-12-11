---
name: implement-ticket-endpoint
description: >-
  Guia a implementação de novos endpoints REST e MCP de chamados na Support AI API
  seguindo a Arquitetura Hexagonal, invariantes de domínio, validação de entrada,
  tratamento de erros com ProblemDetail e regras de cobertura JaCoCo. Use esta skill
  quando solicitado a criar ou atualizar um endpoint de chamado (como registro de chamado
  RF-01 ou atualização de registro de chamado PUT /api/v1/tickets/{id}).
---

# Implementar Endpoint de Chamado (Support AI API)

Use este guia passo a passo sempre que for implementar um novo endpoint de chamado ou estender operações do ciclo de vida de chamados em `com.example.gestao.suporte`.

> **Observação sobre nomenclatura de pacotes**: Os pacotes de infraestrutura existentes neste repositório utilizam `com.example.gestao.suporte.infraestructure.*`. Mantenha exatamente essa grafia ao adicionar novas classes.

## Linha de Base de Referência (`RF-01` e Invariantes de Domínio)

Todo registro de chamado segue o modelo de domínio em `Ticket.java`:
- **Criação (`RF-01`)**: Recebe `title` (`@NotBlank @Size(max = 200)`) e `description` (`@NotBlank @Size(max = 4000)`), inicializando:
  - `id`: `UUID` gerado automaticamente
  - `status`: `Ticket.Status.OPEN`
  - `priority`: `Ticket.Priority.MEDIUM`
  - `aiSummary`: `null`
  - `createdAt`, `updatedAt`: `Instant.now()`
- **Atualização ("Atualizar Registro de Chamado")**:
  - Atualiza `title` e `description` (com `trim` e validação de texto não vazio via `validateText`), preservando `id` e `createdAt`, e atualizando `updatedAt = Instant.now()`.
  - Rejeita modificações em chamados com `Ticket.Status.RESOLVED` lançando `IllegalStateException` (mapeado para HTTP `409 Conflict` via `ProblemDetail`).

---

## Procedimento de Implementação Passo a Passo

### 1. Revisar Requisitos e Contratos
Leia antes de modificar o código:
- [docs/especifica_o_t_cnica_de_requisitos_trs.md](../../../docs/especifica_o_t_cnica_de_requisitos_trs.md)
- [spec/spec_do_sistema_desenvolvido.md](../../../spec/spec_do_sistema_desenvolvido.md)
- [docs/plan.md](../../../docs/plan.md)

### 2. Camada de Domínio (`domain/` — Isolamento Estrito `RNF-01`)
**Restrição**: Nunca importe `org.springframework.*`, `jakarta.persistence.*` ou `org.springframework.ai.*` dentro de `domain/`.

1. **Modelo de Domínio** (`src/main/java/com/example/gestao/suporte/domain/model/Ticket.java`):
   - Mantenha os construtores privados; exponha métodos explícitos de fábrica ou comportamento.
   - Para atualizar um registro de chamado, adicione um método de domínio (ex.: `updateDetails(String title, String description)`):
     - Bloqueie alterações quando `Status.RESOLVED` lançando `IllegalStateException("Cannot update a resolved ticket")`.
     - Valide `title` e `description` com `validateText(...)`.
     - Atualize `this.updatedAt = Instant.now()`.
2. **Porta de Entrada** (`src/main/java/com/example/gestao/suporte/domain/port/in/`):
   - Crie uma interface de caso de uso dedicada (ex.: `UpdateTicketUseCase.java`):
     ```java
     public interface UpdateTicketUseCase {
         Ticket updateTicket(UUID id, String title, String description);
     }
     ```
3. **Porta de Saída** (`src/main/java/com/example/gestao/suporte/domain/port/out/`):
   - Reutilize `TicketRepositoryPort` (`findById`, `save`, `findAll`), a menos que um novo contrato de consulta seja necessário.

### 3. Camada de Aplicação (`application/` — `RNF-02`)
Em `src/main/java/com/example/gestao/suporte/application/service/TicketApplicationService.java`:
- Implemente a nova interface `*UseCase`.
- Anote métodos de escrita no banco com `@Transactional` (e consultas apenas de leitura com `@Transactional(readOnly = true)`).
- Nunca execute chamadas ao LLM / `SupportTriageAgent` dentro de uma transação `@Transactional` aberta.
- Para atualização de chamado:
  ```java
  @Override
  @Transactional
  public Ticket updateTicket(UUID id, String title, String description) {
      Ticket ticket = getById(id);
      ticket.updateDetails(title, description);
      return ticketRepository.save(ticket);
  }
  ```

### 4. Camada de Persistência (`infraestructure/persistence/`)
Verifique se `TicketJpaEntity` e `TicketPersistenceMapper` suportam a operação:
- `createdAt` deve estar anotado com `@Column(nullable = false, updatable = false)`.
- `updatedAt` deve ser mutável (`@Column(nullable = false)`).
- `TicketPersistenceMapper.toEntity(ticket)` deve mapear todos os campos (`id`, `title`, `description`, `status`, `priority`, `aiSummary`, `createdAt`, `updatedAt`).

### 5. Camada Web (`infraestructure/web/` — `RF-05`)
1. **DTO de Requisição** (`src/main/java/com/example/gestao/suporte/infraestructure/web/dto/`):
   - Utilize um `record` Java com Bean Validation seguindo o padrão de `CreateTicketRequest`:
     ```java
     public record UpdateTicketRequest(
             @NotBlank @Size(max = 200) String title,
             @NotBlank @Size(max = 4000) String description
     ) {}
     ```
2. **Controller** (`src/main/java/com/example/gestao/suporte/infraestructure/web/controller/TicketController.java`):
   - Injete o novo `*UseCase` pelo construtor.
   - Adicione o endpoint sob `/api/v1/tickets` (ex.: `@PutMapping("/{id}")`) com `@Valid @RequestBody`.
   - Retorne `TicketResponse.from(...)`:
     - `201 Created` + header `Location` para criação (`POST`).
     - `200 OK` para atualizações (`PUT` / `PATCH`) e consultas (`GET`).
   - Utilize os métodos `@ExceptionHandler` existentes para respostas `ProblemDetail` (RFC 7807):
     - `TicketNotFoundException` -> `404 Not Found` (`"Ticket Not Found"`)
     - `IllegalStateException` -> `409 Conflict` (`"Invalid Ticket State"`)

### 6. Camada de Ferramentas MCP (`infraestructure/mcp/` — `RF-06`, Opcional)
Se a operação também precisar ser exposta a clientes MCP, adicione um método anotado com `@Tool` em `TicketMcpTools.java` delegando para o `*UseCase` e retornando `TicketSummary.from(...)`.

### 7. Testes Automatizados (`src/test/` — `RNF-05`)
Adicione testes unitários cobrindo todas as novas ramificações e fluxos de erro:
1. **Domínio** (`TicketTest.java`): atualização válida, `updatedAt >= createdAt`, rejeição de `title` e `description` nulos/em branco e `IllegalStateException` para chamados `RESOLVED`.
2. **Aplicação** (`TicketApplicationServiceTest.java`): atualização e persistência bem-sucedidas via `ticketRepository.save(...)`, e `TicketNotFoundException` quando o ID não existir.
3. **Controller Web** (`TicketControllerTest.java`): `MockMvc` com `standaloneSetup` validando JSON `200 OK`, `400 Bad Request` em payload inválido, `404 Not Found` (`ProblemDetail`) e `409 Conflict` (`ProblemDetail`).
4. **MCP Tools** (`TicketMcpToolsTest.java`): validação da nova `@Tool` delegando ao caso de uso quando aplicável.

### 8. Sincronização de Documentação
Atualize os documentos do projeto sempre que um novo endpoint ou requisito for adicionado:
- `docs/especifica_o_t_cnica_de_requisitos_trs.md`
- `spec/spec_do_sistema_desenvolvido.md`
- `README.md`

---

## Validação

Execute ambas as verificações após cada implementação:

1. **Isolamento do Domínio (`RNF-01`)** — deve retornar zero ocorrências:
   ```bash
   grep -rn "org\.springframework\|jakarta\.persistence\|org\.springframework\.ai" src/main/java/com/example/gestao/suporte/domain/
   ```
2. **Build Completo, Testes Unitários e Gate JaCoCo (`LINE >= 0.90`, `BRANCH >= 0.85`)**:
   ```bash
   ./mvnw clean verify
   ```
