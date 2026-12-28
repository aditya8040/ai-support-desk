# AI Support Desk

[![CI](https://github.com/aditya8040/ai-support-desk/actions/workflows/ci.yml/badge.svg)](https://github.com/aditya8040/ai-support-desk/actions/workflows/ci.yml)

An AI-powered customer support platform built with Java 21, Spring Boot 4 and Spring AI.

Customers raise tickets. An AI service reads each one, sets its category and priority, writes a summary, and drafts a reply grounded in the store's help articles (RAG). Agents review the draft before anything reaches the customer. An MCP server lets AI assistants such as Claude work with tickets directly.

## Architecture

```mermaid
flowchart LR
    customer([Customer / Agent]) -->|REST + JWT| ticket[ticket-service<br/>:8080]
    assistant([Claude / MCP client]) -->|MCP| mcp[mcp-server<br/>:8082]
    mcp -->|REST| ticket
    mcp -->|REST| ai
    ticket -->|ticket.created| kafka[(Kafka)]
    kafka --> ai[ai-service<br/>:8081]
    ai -->|ticket.enriched| kafka
    kafka --> ticket
    ticket --> pg[(PostgreSQL)]
    ai --> pg
    ai -->|embeddings| vec[(pgvector)]
    ai -->|chat + embeddings| llm[LLM<br/>Ollama / OpenAI / Anthropic]
```

1. A customer creates a ticket. `ticket-service` saves it and, after the commit, publishes `ticket.created`.
2. `ai-service` classifies it, finds the closest help articles in pgvector, drafts a reply, and publishes `ticket.enriched`.
3. `ticket-service` stores the category, priority, summary and draft. Agents see the draft; customers don't.

## Tech stack

| Area | Used |
| --- | --- |
| Language and framework | Java 21, Spring Boot 4.2, Maven multi-module |
| Data | PostgreSQL 17, Spring Data JPA (Hibernate), Flyway, pgvector |
| Messaging | Apache Kafka 4 (KRaft), Spring for Apache Kafka, dead-letter topic |
| AI | Spring AI 2.1: structured output, RAG, MCP server; Ollama, OpenAI or Anthropic |
| Security | Spring Security resource server, JWT (HS256), BCrypt, role-based access |
| Quality | JUnit 5, Mockito, Testcontainers, Spotless (Palantir Java Format) |
| Delivery | Docker multi-stage builds, Docker Compose, GitHub Actions, Prometheus, Grafana |

## Quick start

Requirements: Docker Desktop and Git. Java 21 only if you want to run tests or services outside Docker.

```bash
git clone https://github.com/aditya8040/ai-support-desk.git
cd ai-support-desk && cp .env.example .env
docker compose up --build
```

The first start downloads two Ollama models (about 2.5 GB), so give it a few minutes. To use OpenAI or Anthropic instead, set `AI_PROVIDER` and the key in `.env` (see [AI classification](#ai-classification)).

Then open Swagger UI at http://localhost:8080/swagger-ui.html. The stack starts with demo data:

| Login | Password | Role |
| --- | --- | --- |
| `customer@demo.local` | `demo-password` | Customer, owns 5 sample tickets |
| `agent@demo.local` | `demo-password` | Agent |
| `admin@demo.local` | `demo-password` | Admin |

These accounts exist only when the `demo` profile is active, as it is in Docker Compose.

### Run a service from your IDE

```bash
docker compose up -d postgres kafka ollama ollama-models
./mvnw -pl ticket-service spring-boot:run -Dspring-boot.run.profiles=demo
./mvnw -pl ai-service spring-boot:run
./mvnw -pl mcp-server spring-boot:run
```

### Tests

```bash
./mvnw verify
```

This also checks formatting; run `./mvnw spotless:apply` to fix it. Tests start PostgreSQL and Kafka in Docker with Testcontainers, and use fake AI models, so no API key is needed.

## Project structure

| Module | Port | Purpose |
| --- | --- | --- |
| `ticket-service` | 8080 | Tickets, comments, users and login; publishes ticket events |
| `ai-service` | 8081 | Classification, summaries, knowledge base and reply drafts |
| `mcp-server` | 8082 | MCP tools over the ticket and AI services |
| `common` | - | Kafka event records and topic names shared by the services |

Each service is layered the usual Spring way: `web` (controllers and DTOs), `service`, `repository`, `domain`, plus `security` and `messaging` where needed.

## API

Swagger UI: http://localhost:8080/swagger-ui.html

### Authentication

Register, log in, and send the token as `Authorization: Bearer <token>` on every other request.

```bash
curl -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"riya@example.com","password":"s3cret-pass","fullName":"Riya Shah"}'

curl -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"riya@example.com","password":"s3cret-pass"}'
```

| Role | Can do |
| --- | --- |
| `CUSTOMER` | Create tickets, see and comment on their own tickets |
| `AGENT` | See all tickets, change status and priority, comment |
| `ADMIN` | Everything an agent can do |

New registrations are customers. Tokens are signed JWTs (HS256); set `JWT_SECRET` to your own value outside local development.

### Tickets

| Method | Path | What it does |
| --- | --- | --- |
| POST | `/api/auth/register` | Register a customer account |
| POST | `/api/auth/login` | Get an access token |
| POST | `/api/tickets` | Create a ticket |
| GET | `/api/tickets/{id}` | Get one ticket |
| GET | `/api/tickets?status=OPEN&priority=HIGH&page=0&size=20` | Search with filters and paging |
| PATCH | `/api/tickets/{id}/status` | Change status, staff only (a closed ticket can't be reopened) |
| PATCH | `/api/tickets/{id}/priority` | Change priority, staff only |
| POST | `/api/tickets/{id}/comments` | Add a comment |
| GET | `/api/tickets/{id}/comments` | List comments |
| GET | `/api/tickets/{id}/suggestion` | AI-drafted reply and its source articles, staff only |

Errors come back as RFC 9457 problem details, with field errors for invalid input.

## Events

The ticket service publishes JSON events to Kafka after each database commit, keyed by ticket id.

| Topic | Published when | Consumed by |
| --- | --- | --- |
| `ticket.created` | A ticket is created | `ai-service` |
| `ticket.updated` | Status or priority changes | - |
| `ticket.enriched` | `ai-service` has classified a ticket | `ticket-service` |
| `ticket.created.DLT` | `ai-service` fails a message 3 times, or cannot read it | Manual inspection |

The AI service records each ticket it receives in its own `ai` schema and ignores duplicate deliveries.

## AI classification

For every new ticket, `ai-service` asks a language model (through Spring AI) for a category, a priority and a two-sentence summary, using a structured-output prompt in `ai-service/src/main/resources/prompts/classify-ticket.st`. The ticket service then fills these in. The AI only sets the priority while it is still `UNSET`, so it never overrides an agent.

If the model fails or returns something unusable, the ticket comes back as `UNCLASSIFIED` instead of being lost.

Choose the provider with `AI_PROVIDER`:

| Provider | Setup |
| --- | --- |
| `ollama` (default, free) | `docker compose --profile ollama up -d`, then `docker exec supportdesk-ollama ollama pull llama3.2` and `ollama pull nomic-embed-text` |
| `openai` | Set `OPENAI_API_KEY` in `.env` |
| `anthropic` | Set `ANTHROPIC_API_KEY` in `.env` |

## Knowledge base and suggested replies (RAG)

`ai-service` keeps the store's help articles in PostgreSQL and their embeddings in pgvector. On startup it loads the 24 sample articles in `ai-service/src/main/resources/knowledge-base/articles.json`, adding only new ones.

For each new ticket it finds the three closest articles by meaning, and asks the model to draft a reply using only those articles (`prompts/suggest-reply.st`). Agents see the draft and the article titles it used at `GET /api/tickets/{id}/suggestion`; customers never see drafts. If drafting fails, the ticket still gets its category and summary.

`ai-service` also offers read-only article endpoints for internal use, such as `GET /api/articles/search?query=refund&limit=3` on port 8081.

The embedding size must match the model: 768 for Ollama's `nomic-embed-text` (default), 1536 for OpenAI's `text-embedding-3-small`. Set `VECTOR_DIMENSIONS` if you change it.

Tests use a fake chat model and a word-based fake embedding model, so they never call a real provider and need no API key.

## MCP server

`mcp-server` lets AI assistants work with the support desk through the [Model Context Protocol](https://modelcontextprotocol.io). It is built with Spring AI's MCP server support and serves streamable HTTP at `http://localhost:8082/mcp`.

| Tool | What it does |
| --- | --- |
| `search_tickets` | List tickets, filtered by status and priority |
| `get_ticket` | One ticket with its comments and the AI-drafted reply |
| `search_articles` | Search the help articles by meaning |
| `add_comment` | Add a comment to a ticket (visible to the customer) |

It calls the ticket service as an agent service account, which the ticket service creates on startup from `SERVICE_ACCOUNT_EMAIL` and `SERVICE_ACCOUNT_PASSWORD`. Change both outside local development.

Connect a client:

```bash
# Claude Code
claude mcp add --transport http support-desk http://localhost:8082/mcp

# MCP Inspector, to try the tools in a browser
npx @modelcontextprotocol/inspector
```

For Claude Desktop, add this to `claude_desktop_config.json`:

```json
{
  "mcpServers": {
    "support-desk": {
      "command": "npx",
      "args": ["mcp-remote", "http://localhost:8082/mcp"]
    }
  }
}
```

Then ask, for example: "Show me open high-priority tickets and draft a comment for the oldest one."

## Monitoring

Every service exposes health at `/actuator/health` and Prometheus metrics at `/actuator/prometheus`.

```bash
docker compose --profile monitoring up -d
```

Prometheus runs at http://localhost:9090 and Grafana at http://localhost:3000, with Prometheus already added as a data source.

## Design decisions

- **Events after commit.** Ticket events are sent only once the database transaction commits, so consumers never see a ticket that was rolled back. A transactional outbox would also cover a crash between the commit and the send; it is a natural next step.
- **Idempotent consumers.** Kafka can deliver a message twice, so `ai-service` records each ticket it processes and skips duplicates.
- **AI never blocks a ticket.** If the model fails, the ticket is still sent back, as `UNCLASSIFIED`, and an agent triages it by hand.
- **Agents stay in charge.** The AI priority is only applied while a ticket has none, and reply drafts are only visible to staff.
- **No real AI in tests.** Fake chat and embedding models keep the tests fast, free and repeatable.

## Roadmap

- [x] Phase 0: Repo skeleton, Docker Compose, CI
- [x] Phase 1: Ticket service core (JPA, Flyway, REST, tests)
- [x] Phase 2: Security (JWT, roles)
- [x] Phase 3: Kafka events
- [x] Phase 4: AI classification and summary
- [x] Phase 5: Knowledge base and RAG answers
- [x] Phase 6: MCP server
- [x] Phase 7: One-command run, demo data, monitoring, CI
