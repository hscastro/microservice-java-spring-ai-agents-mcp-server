# Especificação Técnica de Requisitos (TRS) — Support AI API

## 1. Visão Geral

Este documento define os requisitos funcionais e não funcionais da **Support AI API**, um serviço de gestão e triagem inteligente de chamados de suporte construído com **Java**, **Spring Boot**, **Spring AI**, **H2**, **Agentic RAG** e **MCP (Model Context Protocol)** sob **Arquitetura Hexagonal (Ports & Adapters)**.

---

## 2. Requisitos Funcionais (RF)

| ID | Requisito | Descrição Técnica |
| :--- | :--- | :--- |
| **RF-01** | Criação de Chamado | Permitir registrar um novo chamado contendo `title` e `description`, inicializando `status = OPEN`, `priority = MEDIUM`, `aiSummary = null` e *timestamps* (`createdAt`, `updatedAt`). |
| **RF-02** | Consulta e Listagem | Permitir recuperar um chamado por `UUID` ou listar todos os chamados cadastrados. |
| **RF-03** | Consulta de Base de Conhecimento (RAG) | Permitir buscar *runbooks* e políticas internas por similaridade semântica (`topK` e limiar mínimo de similaridade) retornando fonte (`source`) e conteúdo (`content`). |
| **RF-04** | Triagem Autônoma com Agent | Orquestrar o agente para ler os detalhes do chamado, consultar *runbooks* relevantes, classificar `priority` (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`), gerar `aiSummary` conciso e persistir a transição para `status = TRIAGED`. |
| **RF-05** | Exposição via API REST | Disponibilizar endpoints HTTP sob `/api/v1/tickets` (`POST /`, `GET /`, `GET /{id}`, `PUT /{id}`, `POST /{id}/triage`) com validação de entrada e respostas em `ProblemDetail` (RFC 7807) para erros de domínio/recurso. |
| **RF-06** | Exposição via MCP Server | Expor *tools* MCP (`createSupportTicket`, `listSupportTickets`, `runTicketTriage`, `updateSupportTicket`) sobre transporte WebMVC/SSE para consumo por clientes MCP compatíveis. |
| **RF-07** | Atualização de Chamado | Permitir atualizar `title` e `description` de um chamado existente por `UUID`, preservando `id`, `status`, `priority`, `aiSummary` e `createdAt`, atualizando `updatedAt` e bloqueando alterações em chamados `RESOLVED` (`IllegalStateException` / HTTP `409`). |
| **RF-09** | Colaborador Responsável pelo Chamado | Exigir `reporterId` de um colaborador existente e ativo na criação do chamado, preservando o vínculo como responsável pela abertura. |
| **RF-10** | Publicação de Chamados via Kafka | Publicar eventos de criação, atualização e triagem no tópico `support.tickets.events`. A mensagem usa o contrato Avro `TicketChangedEvent`, a chave `ticket.id` e registro no Schema Registry. A persistência usa outbox para publicar somente depois do commit da operação de negócio, com retentativas limitadas em falhas. |
| **RF-11** | Gerenciamento de Colaboradores | Permitir cadastrar e consultar colaboradores por ID ou nome e atualizar nome, e-mail e departamento via REST. A busca por nome é parcial e não diferencia maiúsculas de minúsculas; o e-mail deve ser único. |

---

## 3. Requisitos Não Funcionais (RNF)

| ID | Categoria | Especificação |
| :--- | :--- | :--- |
| **RNF-01** | Manutenibilidade e Desacoplamento | O pacote `domain` não deve depender de classes de `org.springframework.*`, `jakarta.persistence.*` ou `org.springframework.ai.*`. |
| **RNF-02** | Integridade Transacional | Operações de escrita na persistência devem ser transacionais (`@Transactional`), mantendo a invocação ao provedor de LLM fora da transação de banco. |
| **RNF-03** | Resiliência e Controle de Domínio | A operação `Ticket.applyTriage(...)` deve rejeitar chamados com status `RESOLVED` (`IllegalStateException`), resumos vazios/em branco (`IllegalArgumentException`) e prioridades nulas (`NullPointerException`). |
| **RNF-04** | Segurança e Configuração | Credenciais do provedor de IA (`OPENAI_API_KEY`) devem ser fornecidas via variáveis de ambiente, sem chaves *hardcoded* no código ou em `application.yml`. |
| **RNF-05** | Testabilidade e Cobertura | A suíte de testes automatizados deve cobrir domínio, aplicação, *adapters*, *tools*, agente, MCP e *controller*, mantendo cobertura de linhas acima de 90% via JaCoCo. |
| **RNF-06** | Compatibilidade de Ambiente | Compatibilidade com Java 21+, Maven (`mvn` / `./mvnw`) e execução local com H2 e *vector store* em memória. |