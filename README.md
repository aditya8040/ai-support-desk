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

## API (phase 1)

Swagger UI: http://localhost:8080/swagger-ui.html

| Method | Path | What it does |
| --- | --- | --- |
| POST | `/api/tickets` | Create a ticket |
| GET | `/api/tickets/{id}` | Get one ticket |
| GET | `/api/tickets?status=OPEN&priority=HIGH&page=0&size=20` | Search with filters and paging |
| PATCH | `/api/tickets/{id}/status` | Change status (a closed ticket can't be reopened) |
| PATCH | `/api/tickets/{id}/priority` | Change priority |
| POST | `/api/tickets/{id}/comments` | Add a comment |
| GET | `/api/tickets/{id}/comments` | List comments |

Errors come back as RFC 9457 problem details, with field errors for invalid input.

## Roadmap

- [x] Phase 0: Repo skeleton, Docker Compose, CI
- [x] Phase 1: Ticket service core (JPA, Flyway, REST, tests)
- [ ] Phase 2: Security (JWT, roles)
- [ ] Phase 3: Kafka events
- [ ] Phase 4: AI classification and summary
- [ ] Phase 5: Knowledge base and RAG answers
- [ ] Phase 6: MCP server
- [ ] Phase 7: One-command run, CI polish
