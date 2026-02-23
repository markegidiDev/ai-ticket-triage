# AI Ticket Triage

Portfolio project focused on **enterprise CRUD + AI triage**.

This repository shows how to build a support-ticket workflow with:
- solid data modeling in **JPA + PostgreSQL**
- clear service boundaries (ports/adapters style)
- pragmatic **LLM integration** for ticket classification and prioritization
- production-style tests (unit, security, integration, AI contract)

## Features

- Full ticket lifecycle: `NEW -> TRIAGED -> IN_PROGRESS -> RESOLVED -> CLOSED`
- Domain model with real business concerns: priority, SLA, assignment history, audit trail
- Idempotent AI endpoint: `POST /tickets/{id}/triage`
- AI output contract validation with JSON Schema (not exact-text assertions)
- PostgreSQL integration tests with Testcontainers

## Tech Stack

- Backend: Java 17, Spring Boot 3, Spring Web, Spring Data JPA, Spring Security, Bean Validation
- Database: PostgreSQL + Flyway migrations
- AI: Gemini API (`generateContent`) via `LlmClient` port and `GeminiLlmClient` adapter
- API docs: springdoc OpenAPI + Swagger UI
- Frontend: React + TypeScript (Vite), Tailwind, TanStack Query
- Tests: JUnit 5, Mockito, MockMvc, Testcontainers, MockWebServer, JSON Schema validator

## Backend Architecture

Package root: `com.aitickettriage`

- `domain`: entities, enums, lifecycle and SLA rules
- `application`: use cases/services + port interfaces
- `infrastructure`: JPA adapters, security config, LLM adapter
- `api`: REST controllers, DTO mapping, RFC7807-style error handling

## Data Model (JPA + PostgreSQL)

Main entities:
- `Ticket`: title, description, status, priority, SLA due date, assignee
- `Tag`: normalized tags shared by tickets
- `Assignment`: assignment history (`AI` or `ADMIN`)
- `AuditEvent`: immutable audit trail with optional `metadata_json` (`jsonb`)
- `TicketComment`: timeline comments
- `TriageResult`: LLM output persisted per ticket (one-to-one)

Relationships:
- `Ticket` <-> `Tag`: many-to-many (`ticket_tags`)
- `Ticket` -> `TicketComment`: one-to-many
- `Ticket` -> `TriageResult`: one-to-one

## AI Triage Flow

`POST /tickets/{id}/triage` (ADMIN only):
1. Load ticket + recent comments
2. Build prompt and call Gemini
3. Validate model output against `backend/src/main/resources/schemas/triage-output.schema.json`
4. If invalid/failure, apply deterministic fallback
5. Persist triage result, normalized tags, assignment suggestion, and audit metadata

Fallback defaults:
- `category`: `OTHER`
- `suggested_priority`: `P2`
- `suggested_assignee`: `support-tier-1`
- `tags`: `["needs-review"]`
- `confidence`: `0.2`

## REST API Surface

USER endpoints:
- `POST /tickets`
- `GET /tickets/{id}`
- `GET /tickets?mine=true&page&size&sort`
- `POST /tickets/{id}/comments`

ADMIN endpoints:
- `GET /admin/tickets` (filters: status, priority, date range, tag, assignee)
- `PATCH /admin/tickets/{id}`
- `DELETE /admin/tickets/{id}`
- `POST /admin/tickets/{id}/comments`
- `GET /admin/tickets/{id}/audit`
- `POST /tickets/{id}/triage`

Demo credentials:
- `user1 / password` (`ROLE_USER`)
- `admin / password` (`ROLE_ADMIN`)

## Local Setup

Prerequisites:
- Java 17+
- Maven 3.9+
- Node.js 20+
- Docker + Docker Compose

Create `.env` in repository root:

```env
GEMINI_API_KEY=your_key_here
GEMINI_MODEL=gemini-3-flash-preview
APP_CORS_ALLOWED_ORIGINS=http://localhost:5200
```

Run backend + postgres:

```bash
docker compose up --build
```

Run frontend:

```bash
cd frontend
npm install
npm run dev
```

Useful URLs:
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI spec: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/actuator/health`

## Testing

Backend:

```bash
cd backend
mvn test
```

Included test coverage:
- domain and service unit tests
- API/security tests with MockMvc
- repository integration test on PostgreSQL Testcontainers
- AI contract test on JSON schema
- Gemini adapter tests with MockWebServer

Frontend build check:

```bash
cd frontend
npm run build
```

## Repository Layout

```text
backend/
frontend/
docker-compose.yml
README.md
```
