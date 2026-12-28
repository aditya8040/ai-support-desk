# AI Support Desk

An AI-powered support ticket platform built with Java 21 and Spring Boot 4.

Customers raise tickets. An AI service sorts and summarizes them and suggests answers from a knowledge base (RAG). An MCP server lets AI assistants such as Claude look up tickets and help articles.

> Work in progress: built in phases. See the roadmap below.

## Tech stack

- Java 21, Spring Boot 4.2, Maven (multi-module)
- PostgreSQL with pgvector, Spring Data JPA, Flyway
- Apache Kafka (KRaft mode)
- Spring AI 2.1 (LLM calls, RAG, MCP server)
- Spring Security with JWT
- Docker Compose, GitHub Actions, JUnit 5, Testcontainers

## Modules

| Module | Port | Purpose |
| --- | --- | --- |
| `ticket-service` | 8080 | Tickets, users, comments, login |
| `ai-service` | 8081 | Classifies and summarizes tickets, suggests answers |
| `mcp-server` | 8082 | Exposes tickets and help articles as MCP tools |
| `common` | - | Shared event classes |

## Run locally

Requirements: Java 21, Docker Desktop, Git.

```bash
git clone https://github.com/aditya8040/ai-support-desk.git
cd ai-support-desk
cp .env.example .env
docker compose up -d          # PostgreSQL + Kafka
./mvnw -pl ticket-service spring-boot:run
```

Check it is up: http://localhost:8080/actuator/health

Run all tests:

```bash
./mvnw verify
```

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

## Roadmap

- [x] Phase 0: Repo skeleton, Docker Compose, CI
- [x] Phase 1: Ticket service core (JPA, Flyway, REST, tests)
- [x] Phase 2: Security (JWT, roles)
- [x] Phase 3: Kafka events
- [x] Phase 4: AI classification and summary
- [x] Phase 5: Knowledge base and RAG answers
- [x] Phase 6: MCP server
- [ ] Phase 7: One-command run, CI polish
