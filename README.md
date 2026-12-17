# Support AI API

API REST em Java e Spring Boot para gerenciamento e triagem inteligente de tickets de suporte.

O projeto combina Arquitetura Hexagonal, Spring AI, um agente autônomo de triagem, ferramentas MCP, RAG (Retrieval-Augmented Generation) e testes unitários. A persistência usa um banco H2 em memória, reiniciado a cada execução da aplicação.

## Funcionalidades

- Criação, atualização, consulta e listagem de tickets.
- Cadastro, consulta, listagem, busca e atualização de colaboradores.
- Triagem automática com OpenAI.
- Agente que consulta os dados do ticket e runbooks internos.
- Classificação de prioridade como `LOW`, `MEDIUM`, `HIGH` ou `CRITICAL`.
- Resumo técnico em português e atualização persistida do ticket.
- RAG com ingestion de runbooks/SLA em um vector store em memória.
- Exposição de operações de tickets como ferramentas MCP.
- Publicação de eventos de tickets em Kafka com schema Avro.
- Banco H2 acessível por console web.
- Testes unitários, testes de infraestrutura e relatório de cobertura JaCoCo.

## Arquitetura

O projeto segue a Arquitetura Hexagonal (Ports & Adapters):

```text
src/main/java/com/example/gestao/suporte/
├── domain/
│   ├── model/                 # Entidade Ticket e enums Status/Priority
│   ├── exception/             # Exceções de domínio
│   └── port/
│       ├── in/                # CreateTicket, GetTicket, UpdateTicket e TriageTicket
│       └── out/               # Repositório e base de conhecimento
├── application/
│   └── service/               # Orquestração dos casos de uso
└── infraestructure/
    ├── web/                   # Controller REST e DTOs
    ├── persistence/           # JPA, mapper e adapters H2
    ├── ai/
    │   ├── agents/            # SupportTriageAgent
    │   ├── tools/             # Tools utilizadas pelo agente
    │   └── OpenAiApiKeyValidator.java
    ├── mcp/                   # Ferramentas MCP de tickets
    ├── knowledge/             # Ingestion e adapter RAG
    └── vectorstore/           # Configuração do SimpleVectorStore
```

## Tecnologias

- Java 21
- Spring Boot 4.2
- Spring Web MVC
- Spring Data JPA
- Spring Validation
- Spring AI 2.1
- OpenAI Chat
- MCP Server WebMVC
- H2 Database
- Maven Wrapper
- JUnit 5, Mockito e AssertJ
- JaCoCo

## Pré-requisitos

- JDK 21
- Maven não precisa ser instalado; use o Maven Wrapper incluído no projeto
- Chave válida da OpenAI para executar o agente ou os endpoints de triagem

## Configuração local

Configure a chave como variável de ambiente:

```bash
export OPENAI_API_KEY="sua-chave-openai"
```

No Linux também é possível executar sem exportar a variável:

```bash
OPENAI_API_KEY="sua-chave-openai" ./mvnw spring-boot:run
```

O valor é configurado em `src/main/resources/application.yaml`:

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY:}
      chat:
        options:
          model: gpt-4o-mini
          temperature: 0.2
```

A aplicação valida a chave na inicialização e não aceita variáveis vazias ou placeholders literais como `${OPENAI_API_KEY}`.

> O perfil `test` usa uma chave fictícia e desativa a ingestion de conhecimento. Ele é destinado aos testes automatizados, não à execução real da triagem.

## Executando o projeto

Para executar em desenvolvimento com o perfil local padrão:

```bash
export OPENAI_API_KEY="sua-chave-openai"
./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=default"
```

A aplicação ficará disponível em `http://localhost:8080`.

Também é possível gerar o executável e iniciá-lo diretamente:

```bash
./mvnw clean package
java -jar target/demo-gestao-suporte-0.0.1-SNAPSHOT.jar --spring.profiles.active=default
```

No Windows, use `mvnw.cmd` em vez de `./mvnw`.

## Kafka e Schema Registry

Inicie a infraestrutura local:

```bash
docker compose up -d
docker compose ps
```

Kafka fica disponível em `localhost:9092` e o Schema Registry em `http://localhost:8081`.

O evento publicado usa o tópico `support.tickets.events`, a chave UUID do chamado e o schema Avro
`src/main/avro/ticket-changed-event.avsc`. O subject registrado é
`support.tickets.events-value`, com compatibilidade inicial `BACKWARD`.

As operações de criação, atualização e triagem persistem o evento na tabela `ticket_event_outbox`
na mesma transação do chamado. Um scheduler publica os eventos pendentes após o commit e aplica
retentativas limitadas em caso de falha.

Variáveis configuráveis:

```bash
export KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
export SCHEMA_REGISTRY_URL="http://localhost:8081"
```

Com a aplicação em execução, acompanhe as mensagens decodificadas pelo Schema Registry:

```bash
docker compose exec schema-registry kafka-avro-console-consumer \
  --bootstrap-server kafka:29092 \
  --topic support.tickets.events \
  --from-beginning \
  --property schema.registry.url=http://schema-registry:8081
```

O consumidor mostra os eventos existentes e continua aguardando os novos. Crie, atualize ou faça
a triagem de um ticket para gerar um evento; interrompa a leitura com `Ctrl+C`. Para conferir se o
tópico existe, execute `docker compose exec kafka kafka-topics --bootstrap-server localhost:9092 --list`.

Para encerrar:

```bash
docker compose down
```

## Logs

As requisições REST em `/api/` são registradas com método, caminho, status HTTP e duração. Respostas 4xx são logadas como `WARN`, respostas 5xx como `ERROR` e as demais como `INFO`. O serviço também registra eventos de criação, atualização e triagem; consultas detalhadas ficam em `DEBUG`.

Os logs não incluem corpo da requisição/resposta, parâmetros de query, título, descrição ou resumo dos tickets. O nível padrão para os pacotes da aplicação é `INFO` e pode ser alterado, por exemplo, com `LOGGING_LEVEL_COM_EXAMPLE_GESTAO_SUPORTE=DEBUG`.

A aplicação imprime os logs no terminal onde foi iniciada. Para ativar `DEBUG` durante a execução:

```bash
LOGGING_LEVEL_COM_EXAMPLE_GESTAO_SUPORTE=DEBUG \
  ./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=default"
```

Os logs dos containers Kafka e Schema Registry podem ser acompanhados com:

```bash
docker compose logs -f kafka schema-registry
```

## API REST

### Colaboradores

Os campos `name`, `email` e `department` são obrigatórios. Os limites são, respectivamente,
150, 200 e 100 caracteres; `email` também deve ter formato válido. A criação retorna `201 Created`;
e-mail já cadastrado retorna `409 Conflict`.

Cadastre um colaborador:

```bash
curl -X POST http://localhost:8080/api/v1/employees \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Maria Silva",
    "email": "maria.silva@empresa.com",
    "department": "Suporte"
  }'
```

Use o `id` retornado para consultar os dados do colaborador:

```bash
curl http://localhost:8080/api/v1/employees/11111111-1111-1111-1111-111111111111
```

Busque colaboradores por nome (correspondência parcial, sem distinção entre maiúsculas e minúsculas):

```bash
curl "http://localhost:8080/api/v1/employees?name=Maria%20Silva"
```

Atualize nome, e-mail e departamento com `PUT /api/v1/employees/{id}`:

```bash
curl -X PUT http://localhost:8080/api/v1/employees/11111111-1111-1111-1111-111111111111 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Maria Souza",
    "email": "maria.souza@empresa.com",
    "department": "Operações"
  }'
```

A busca por nome é parcial e não diferencia maiúsculas de minúsculas. Sem o parâmetro `name`,
`GET /api/v1/employees` lista todos os colaboradores. A atualização retorna `200 OK`, ou `400`
para dados inválidos, `404` para ID inexistente e `409` para e-mail já cadastrado.

Base URL: `http://localhost:8080/api/v1/tickets`

### Criar ticket

O `reporterId` deve ser o ID de um colaborador existente e ativo. Cadastre um colaborador
em `POST /api/v1/employees` ou use um ID já existente; substitua o UUID do exemplo pelo ID retornado.

```bash
curl -X POST http://localhost:8080/api/v1/tickets \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Falha no checkout",
    "description": "Os pagamentos retornam HTTP 500 durante o checkout",
    "reporterId": "11111111-1111-1111-1111-111111111111"
  }'
```

Campos obrigatórios:

- `title`: texto não vazio, máximo de 200 caracteres.
- `description`: texto não vazio, máximo de 4000 caracteres.
- `reporterId`: UUID de um colaborador existente e ativo.

Retorno inicial:

- `status`: `OPEN`
- `priority`: `MEDIUM`
- `aiSummary`: `null`

### Listar tickets

```bash
curl http://localhost:8080/api/v1/tickets
```

### Buscar ticket por ID

```bash
curl http://localhost:8080/api/v1/tickets/{ticketId}
```

### Atualizar ticket

```bash
curl -X PUT http://localhost:8080/api/v1/tickets/{ticketId} \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Falha crítica no checkout",
    "description": "Os pagamentos retornam HTTP 500 ao finalizar compra com cartão"
  }'
```

Campos obrigatórios:

- `title`: texto não vazio, máximo de 200 caracteres.
- `description`: texto não vazio, máximo de 4000 caracteres.

Comportamento e retorno:

- Retorna HTTP `200 OK` com os dados atualizados do ticket (`title`, `description` e `updatedAt`).
- Preserva `id`, `status`, `priority`, `aiSummary` e `createdAt`.
- Tickets com status `RESOLVED` não podem ser atualizados (HTTP `409`).

### Executar triagem por IA

```bash
curl -X POST http://localhost:8080/api/v1/tickets/{ticketId}/triage
```

Após a triagem, o ticket passa para `TRIAGED`, recebe uma prioridade definida pelo agente e um resumo em `aiSummary`.

Erros conhecidos são retornados no formato `ProblemDetail`:

- Ticket inexistente: HTTP `404`.
- Triagem ou atualização de ticket resolvido: HTTP `409`.
- Payload inválido: HTTP `400`.

## Agent e RAG

O `SupportTriageAgent` recebe o ID do ticket e segue um fluxo determinístico:

1. Consulta os dados completos do ticket.
2. Pesquisa runbooks e políticas de SLA relevantes no vector store.
3. Classifica a prioridade conforme os documentos recuperados.
4. Gera um resumo técnico em português.
5. Persiste prioridade, resumo e estado `TRIAGED`.

As tools disponíveis ao agente são:

| Tool | Responsabilidade |
|---|---|
| `getTicketDetails` | Busca um ticket pelo UUID |
| `searchRunbooks` | Pesquisa os 3 documentos mais relevantes com threshold de similaridade `0.65` |
| `saveTicketTriage` | Persiste prioridade e resumo |

Na inicialização, `KnowledgeIngestionRunner` adiciona ao `SimpleVectorStore` três documentos internos de exemplo: pagamentos, autenticação/SSO e política de SLA.

Como o vector store é em memória, os dados são recarregados a cada execução da aplicação e não persistem quando o processo termina.

## MCP (Model Context Protocol)

O servidor MCP WebMVC expõe operações de suporte por tools anotadas com `@Tool`:

| Tool MCP | Função |
|---|---|
| `createSupportTicket` | Cria um ticket |
| `listSupportTickets` | Lista todos os tickets |
| `runTicketTriage` | Executa a triagem por IA |
| `updateSupportTicket` | Atualiza título e descrição de um ticket |

O nome e a versão do servidor estão configurados em `application.yaml`:

```yaml
spring:
  ai:
    mcp:
      server:
        name: support-ticket-mcp-server
        version: 1.0.0
```

Essas tools permitem que um cliente MCP crie, liste, atualize e execute a triagem de tickets sem chamar diretamente a API REST.

## Console H2

Com a aplicação em execução, acesse:

- Console: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:supportdb`
- Usuário: `sa`
- Senha: vazia

O banco usa `DB_CLOSE_DELAY=-1`, mantendo os dados enquanto o processo da aplicação estiver ativo.

## Testes

Os testes cobrem domínio, aplicação, controller REST, persistência, agente, tools, validação da chave OpenAI e infraestrutura RAG.

Execute toda a suíte:

```bash
./mvnw test
```

Os testes usam o perfil `test`, definido em `src/main/resources/application-test.yaml`, com:

- ingestão RAG desativada;
- chave OpenAI fictícia;
- banco H2 em memória.

Execute verificações completas e cobertura mínima:

```bash
./mvnw clean verify
```

O JaCoCo exige, no build configurado, pelo menos:

- 90% de cobertura de linhas;
- 85% de cobertura de branches.

O relatório HTML é gerado em:

```text
target/site/jacoco/index.html
```

Os relatórios individuais do Surefire ficam em `target/surefire-reports`.

## Estrutura principal

```text
.
├── pom.xml
├── mvnw / mvnw.cmd
├── src/main/java/com/example/gestao/suporte/
├── src/main/resources/application.yaml
├── src/main/resources/application-test.yaml
├── src/test/java/com/example/gestao/suporte/
└── target/
```
