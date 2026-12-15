# PulseOps MCP — AI Incident Triage Assistant

An AI-powered incident triage backend built with **Java 21**, **Spring Boot 4.2.0**, **Spring AI 2.1.0**, and **Google Gemini (`gemini-3.5-flash-lite`)** using a decoupled **MCP Server + Triage Agent** architecture.
PulseOps MCP is an AI Incident Triage Assistant built with Java 21, Spring Boot, Spring AI, and Gemini (gemini-3.5-flash-lite) using a decoupled MCP server (:8081) and triage agent (:8080) architecture. The MCP server exposes telemetry and ticket tools while supporting live log/deployment ingestion and ticket lifecycle management, and the triage agent correlates service health, deployments, and logs to diagnose root causes and create approved incident tickets. It also includes request ID and latency logging, structured triage responses, and a lightweight browser console (index.html).

## Architecture

- **MCP Server (`:8081`)**: Exposes MCP tools over `/mcp` (`searchLogs`, `getServiceHealth`, `getRecentDeployments`, `createIncidentTicket`), maintains thread-safe telemetry & ticket state, and provides REST endpoints for live event injection and ticket management.
- **Triage Agent (`:8080`)**: Exposes `POST /api/triage`, connects to `http://localhost:8081/mcp` as an MCP client, runs Gemini with tool calling, logs request IDs and latency, and returns a structured triage response.

## Run Configurations (IntelliJ IDEA)

### 1. PulseOps MCP Server (`:8081`)
- **Environment Variables**:
    - `SERVER_PORT=8081`
    - `SPRING_AI_MCP_CLIENT_ENABLED=false`
    - `GEMINI_API_KEY=<your-gemini-api-key>` (or `-Dspring.ai.google.genai.api-key=<your-gemini-api-key>`)

### 2. PulseOps Triage Agent (`:8080`)
- **Environment Variables**:
    - `SERVER_PORT=8080`
    - `SPRING_AI_MCP_CLIENT_ENABLED=true`
    - `GEMINI_API_KEY=<your-gemini-api-key>` (or `-Dspring.ai.google.genai.api-key=<your-gemini-api-key>`)

> Start the **8081 MCP Server** first, then start the **8080 Triage Agent**.

## API Endpoints

### Triage Agent (`http://localhost:8080`)
- `POST /api/triage` — Accepts `{"prompt": "..."}`, validates non-blank input, calls Gemini with MCP tools, logs `requestId` and `durationMs`, and returns structured `TriageResponse`.

### Telemetry & Tickets (`http://localhost:8081`)
- `POST /api/telemetry/logs` — Appends a live log entry and optionally updates `ServiceHealth`.
- `POST /api/telemetry/deployments` — Adds a deployment/config diff record and optionally updates `ServiceHealth`.
- `GET /api/tickets` — Lists all created incident tickets.
- `GET /api/tickets/{ticketId}` — Fetches a specific ticket by ID.
- `PATCH /api/tickets/{ticketId}/status` — Updates ticket status (`{"status": "IN_PROGRESS"}`).


## UI:
Interactive Web UI (src/main/resources/static/index.html): A single-page browser console served from Spring Boot's static resources that lets you run AI triage prompts, approve P1 tickets, inject live telemetry logs, and view created tickets without needing Postman or curl.



## FUNCTIONING:
UI Button / Action                  Backend Service & Port                              Exact API Called & What It Does
Run Triage                          Triage Agent (:8080)                                "Sends POST http://localhost:8080/api/triage with {""prompt"": ""<textarea text>""}. Gemini queries MCP tools on :8081 (getServiceHealth, getRecentDeployments, searchLogs) and returns root-cause analysis plus metadata (requestId, durationMs, suspectedService)."
Approve P1 Ticket                   Triage Agent (:8080) → MCP Server (:8081)           "Sends POST http://localhost:8080/api/triage with APPROVED_CREATE_TICKET — create a P1 incident ticket for <service>.... Gemini invokes createIncidentTicket on :8081, saving a new INC-... ticket in MockTelemetryStore."
Ingest Log & Mark DEGRADED          MCP Server (:8081)                                  "Sends POST http://localhost:8081/api/telemetry/logs with the selected service, timestamp, generated traceId, message, and updatedHealth (status: ""DEGRADED""), appending the log and updating health in memory."
Refresh Tickets                     MCP Server (:8081)                                  "Sends GET http://localhost:8081/api/tickets to fetch all created incident tickets (INC-...) and their current status (OPEN, IN_PROGRESS, RESOLVED)."
Update Ticket Status                MCP Server (:8081)                                  "Sends PATCH http://localhost:8081/api/tickets/{ticketId}/status with `{""status"": ""<OPEN"


