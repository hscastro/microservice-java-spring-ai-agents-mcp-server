# Support AI API — Spring Boot, Agent, MCP & H2

API REST desenvolvida em **Java** e **Spring Boot** com **Arquitetura Hexagonal (Ports & Adapters)**, persistência em banco **H2**, orquestração por **AI Agent** e exposição de ferramentas via **MCP (Model Context Protocol)** utilizando **Spring AI**.

O projeto demonstra como integrar capacidades de IA e MCP sem acoplar regras de negócio a frameworks web, provedores de LLM ou bancos de dados.

---

## Sumário

- [Arquitetura](#arquitetura)
- [Tecnologias Utilizadas](#tecnologias-utilizadas)
- [Estrutura do Projeto](#estrutura-do-projeto)
- [Pré-requisitos](#pré-requisitos)
- [Configuração Local](#configuração-local)
- [Executando a Aplicação](#executando-a-aplicação)
- [Testando os Endpoints REST](#testando-os-endpoints-rest)
- [Acessando o Console H2](#acessando-o-console-h2)
- [Integração com MCP (Model Context Protocol)](#integração-com-mcp-model-context-protocol)
- [Boas Práticas Aplicadas](#boas-práticas-aplicadas)

---

## Arquitetura

O sistema segue os princípios da **Arquitetura Hexagonal**:

- **Domain (`domain/`)**: Contém a entidade rica `Ticket`, suas regras de estado (`applyTriage`), exceções de domínio e as portas de entrada (`UseCase`) e saída (`RepositoryPort`). Não depende de Spring, JPA ou Spring AI.
- **Application (`application/`)**: Coordena os casos de uso (`TicketApplicationService`), gerencia transações e orquestra a chamada ao agente mantendo transações curtas.
- **Infrastructure (`infrastructure/`)**:
    - `web/`: Controllers REST, DTOs e respostas de erro padronizadas (`ProblemDetail`).
    - `persistence/`: Entidades JPA (`TicketJpaEntity`), mapeadores (`TicketPersistenceMapper`) e adapter para o banco H2.
    - `ai/`: Agente de triagem (`SupportTriageAgent`) e ferramentas (`@Tool`) usadas pelo modelo.
    - `mcp/`: Ferramentas expostas via servidor MCP (`TicketMcpTools`) para consumo por clientes MCP compatíveis.

---

## Tecnologias Utilizadas

- **Java** (JDK 21 recomendado)
- **Spring Boot** (Web, Validation, Data JPA)
- **Spring AI** (OpenAI Chat Client & MCP Server WebMVC)
- **H2 Database** (banco em memória com console web habilitado)
- **Maven** (gerenciamento de dependências e build)

## Configuração da chave OpenAI

Antes de iniciar a aplicação, configure `OPENAI_API_KEY` no ambiente de execução com uma chave válida emitida pela OpenAI. Não use o texto literal `${OPENAI_API_KEY}` como valor da variável. A aplicação valida a configuração ao iniciar e informa claramente quando a chave está ausente ou contém um placeholder.

---

## Estrutura do Projeto

```text
support-ai-api/
├── pom.xml
└── src/
    └── main/
        ├── java/com/example/supportai/
        │   ├── SupportAiApplication.java
        │   ├── domain/
        │   │   ├── exception/TicketNotFoundException.java
        │   │   ├── model/Ticket.java
        │   │   └── port/
        │   │       ├── in/
        │   │       │   ├── CreateTicketUseCase.java
        │   │       │   ├── GetTicketUseCase.java
        │   │       │   └── TriageTicketUseCase.java
        │   │       └── out/TicketRepositoryPort.java
        │   ├── application/
        │   │   └── service/TicketApplicationService.java
        │   └── infrastructure/
        │       ├── ai/
        │       │   ├── agent/SupportTriageAgent.java
        │       │   └── tools/TicketAgentTools.java
        │       ├── mcp/TicketMcpTools.java
        │       ├── persistence/
        │       │   ├── TicketRepositoryAdapter.java
        │       │   ├── entity/TicketJpaEntity.java
        │       │   ├── mapper/TicketPersistenceMapper.java
        │       │   └── repository/SpringDataTicketRepository.java
        │       └── web/
        │           ├── controller/TicketController.java
        │           └── dto/
        │               ├── CreateTicketRequest.java
        │               └── TicketResponse.java
        └── resources/
            └── application.yml

