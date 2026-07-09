# Clinica Smart Roma — AI Healthcare Booking Assistant

<p align="center">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.2.6-brightgreen" alt="Spring Boot">
  <img src="https://img.shields.io/badge/LangChain4j-1.0.0--beta3-orange" alt="LangChain4j">
  <img src="https://img.shields.io/badge/Vue-3.5-blue" alt="Vue 3">
  <img src="https://img.shields.io/badge/Java-17-red" alt="Java 17">
</p>

## Overview

**Clinica Smart Roma** is a full-stack AI medical assistant built with the **LangChain4j** framework, embodied as the virtual doctor "Dr. Smart". It simulates the real Italian healthcare booking workflow — including GP referrals (*impegnativa*), Codice Fiscale patient identification, and *mattina*/*pomeriggio* time-slot conventions.

The system integrates Large Language Models (LLM), Retrieval-Augmented Generation (RAG), Function Calling, and streaming responses to deliver an end-to-end online service covering consultation, triage, and appointment management.

## Preview

![Clinica Smart Roma — Frontend UI](docs/preview.png)

## Features

| Feature | Description |
|---------|-------------|
| **AI Medical Consultation** | Evidence-based advice on symptoms, causes, treatment options, and when to seek care |
| **Intelligent Triage** | Recommends the most appropriate department based on patient symptoms |
| **Smart Appointment Booking** | Natural-language booking flow with built-in availability check, past-date guard, *impegnativa* awareness, and Codice Fiscale collection |
| **Appointment Cancellation** | Conversational cancellation with automatic slot release |
| **Real-time Schedule Availability** | Atomic capacity checking against the `doctor_schedule` table — no overbooking |
| **Contextual Memory** | MongoDB-persisted chat history (up to 40 messages per session) with per-user isolation |
| **RAG Knowledge Base** | Clinic documents (departments, schedules, payment info) vectorised into Pinecone; retrieved at query time to ground AI responses |
| **Conversation History** | Recent sessions listed in the sidebar (localStorage); click any entry to resume a previous conversation |
| **Multilingual Support** | Responds in the language of the user's current message (English / Italian) |
| **Rate Limiting** | Per-IP sliding-window limit (10 requests / minute) to control API costs |

## Architecture

```
Frontend (Vue 3 + Vite)
    │  SSE streaming via Axios onDownloadProgress
    │  Vite Dev Proxy  →  /api/*  →  127.0.0.1:8080
    ▼
Backend (Spring Boot 3.2 + WebFlux)
    │  RateLimitInterceptor  →  10 req/min per IP
    │  ClinicaSmartController  →  Flux<String> streaming response
    │  ClinicaSmartAgent       →  @AiService (LangChain4j)
    ├─ LLM:    OpenAI gpt-4o-mini  (streaming chat)
    ├─ RAG:    Pinecone vector retrieval  (nomic-embed-text embeddings via Ollama)
    ├─ Tools:  AppointmentTools  →  MySQL  (book / cancel / query)
    └─ Memory: MongoChatMemoryStore  →  MongoDB
```

| Layer | Technology |
|-------|-----------|
| Backend framework | Spring Boot 3.2.6 + WebFlux (`Flux<String>` streaming) |
| AI framework | LangChain4j 1.0.0-beta3 (AI Service / RAG / Function Calling) |
| Frontend | Vue 3.5 + Element Plus + Vite 5 |
| Business database | MySQL 8.x (appointments + doctor schedules) |
| Chat memory | MongoDB 6.0 (session-scoped JSON persistence) |
| Vector database | Pinecone (RAG retrieval) |
| Chat model | OpenAI `gpt-4o-mini` (cloud, requires `OPENAI_API_KEY`) |
| Embedding model | Ollama `nomic-embed-text` (local, used for Pinecone ingestion and retrieval) |
| ORM | MyBatis-Plus 3.5.11 |

## Key Design Decisions

**Atomic Booking — No Overbooking, No Duplicates**

Slot availability is enforced at the database level. A single atomic SQL statement both checks and claims a slot:

```sql
UPDATE doctor_schedule
SET booked_count = booked_count + 1
WHERE doctor_name=? AND department=? AND date=? AND time=? AND booked_count < capacity
```

Zero affected rows means the slot is full; one affected row means the claim succeeded. The `bookAppointment` tool also embeds an availability pre-check and a past-date guard in Java code before attempting the claim, so the booking flow is correct regardless of whether the model calls `queryDepartment` first. The whole operation is wrapped in `@Transactional` — if the `appointment` INSERT hits the unique index (duplicate booking), the transaction rolls back automatically.

**Streaming Responses + Chat Memory**

`ClinicaSmartAgent.chat()` returns `Flux<String>`. The frontend uses Axios's `onDownloadProgress` callback to accumulate tokens in real time, producing a typewriter effect. Chat memory is keyed by `@MemoryId Long memoryId`, stored in MongoDB, and isolated per browser session (up to 40 messages).

**Date-aware System Prompt**

The current date is injected into the system prompt at request time via LangChain4j's `@V("current_date")` parameter, so the model always knows today's date when handling appointment requests.

**Pluggable Model Providers**

The active chat model is OpenAI `gpt-4o-mini`, configured via `application.properties`. The Ollama streaming model block is preserved but commented out — switching back requires uncommenting it and changing the `streamingChatModel` bean name in `ClinicaSmartAgent.java`. The embedding model always uses Ollama `nomic-embed-text` locally (Pinecone was indexed with its vector dimensions, so switching embedding models would require full re-ingestion).

**Rate Limiting**

`RateLimitInterceptor` implements a per-IP sliding-window counter (10 requests per 60 seconds) using a `ConcurrentHashMap<String, ConcurrentLinkedDeque<Long>>`. Requests that exceed the limit receive HTTP 429 before reaching the LLM layer, keeping OpenAI API costs bounded.

## Project Structure

```
ClinicaSmart/
├── backend/
│   ├── src/main/java/.../langchain4j/
│   │   ├── ClinicaSmartApp.java           # Spring Boot entry point
│   │   ├── assistant/
│   │   │   └── ClinicaSmartAgent.java     # @AiService: RAG + tools + memory + streaming
│   │   ├── bean/
│   │   │   ├── ChatForm.java              # Request DTO (memoryId + message)
│   │   │   └── ChatMessages.java          # MongoDB document (memoryId + content)
│   │   ├── config/
│   │   │   ├── ClinicaSmartAgentConfig.java  # ChatMemoryProvider + ContentRetriever beans
│   │   │   ├── EmbeddingStoreConfig.java     # Pinecone EmbeddingStore bean
│   │   │   ├── RateLimitInterceptor.java     # Per-IP sliding-window rate limiter
│   │   │   └── WebConfig.java               # Registers RateLimitInterceptor
│   │   ├── controller/
│   │   │   ├── ClinicaSmartController.java   # POST /clinica-smart/chat
│   │   │   └── GlobalExceptionHandler.java   # @RestControllerAdvice
│   │   ├── entity/
│   │   │   ├── Appointment.java           # username / idCard / department / date / time / doctorName
│   │   │   └── DoctorSchedule.java        # doctorName / department / date / time / capacity / bookedCount
│   │   ├── mapper/
│   │   │   ├── AppointmentMapper.java
│   │   │   └── DoctorScheduleMapper.java
│   │   ├── service/
│   │   │   ├── AppointmentService.java
│   │   │   ├── DoctorScheduleService.java
│   │   │   └── impl/
│   │   │       ├── AppointmentServiceImpl.java      # bookWithCapacityCheck (@Transactional)
│   │   │       └── DoctorScheduleServiceImpl.java   # tryClaimSlot / releaseSlot (atomic UPDATE)
│   │   ├── store/
│   │   │   └── MongoChatMemoryStore.java  # Custom ChatMemoryStore (MongoDB upsert)
│   │   └── tools/
│   │       └── AppointmentTools.java      # @Tool: bookAppointment / cancelAppointment / queryDepartment
│   └── src/main/resources/
│       ├── application.properties         # All config (OpenAI / Ollama / MySQL / MongoDB / Pinecone)
│       ├── doctor_schedule.sql            # DDL + sample schedule data
│       └── xhaozhi-prompt-template.txt   # Dr. Smart system prompt
├── backend/src/test/java/.../langchain4j/
│   ├── EmbeddingTest.java                 # One-time knowledge base ingestion into Pinecone
│   ├── tools/
│   │   └── AppointmentToolsTest.java      # Mockito unit tests (6 tests)
│   └── service/impl/
│       └── AppointmentServiceImplTest.java # Mockito unit tests (2 tests)
└── frontend/
    └── src/
        ├── main.js                        # Vue entry point, Element Plus registration
        ├── App.vue                        # Root component
        └── components/
            └── ChatWindow.vue             # Full chat UI with SSE streaming, conversation history
```

## Quick Start

### Prerequisites

- JDK 17+
- Apache Maven 3.6+
- Node.js 18+
- MySQL 8.x
- MongoDB 6.0 (Docker recommended)
- [Ollama](https://ollama.com/) installed locally (for embeddings only)
- OpenAI API key (`gpt-4o-mini` access)

### Step 1 — Pull the embedding model

```bash
ollama pull nomic-embed-text
```

### Step 2 — Start MongoDB (Docker)

```bash
docker run -d --name clinica-mongo -p 27017:27017 mongo:6.0
```

### Step 3 — Initialise MySQL

Run the following in your MySQL client:

```sql
CREATE DATABASE IF NOT EXISTS clinica_smart CHARACTER SET utf8mb4;
USE clinica_smart;

CREATE TABLE IF NOT EXISTS appointment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100),
    id_card VARCHAR(50),
    department VARCHAR(100),
    date VARCHAR(20),
    time VARCHAR(20),
    doctor_name VARCHAR(100),
    UNIQUE KEY uk_appointment (username, id_card, department, date, time)
);

CREATE TABLE IF NOT EXISTS doctor_schedule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doctor_name VARCHAR(100) NOT NULL,
    department VARCHAR(100) NOT NULL,
    date VARCHAR(20) NOT NULL,
    time VARCHAR(20) NOT NULL,
    capacity INT NOT NULL,
    booked_count INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_doctor_slot (doctor_name, department, date, time)
);
```

Then insert schedule rows (see `backend/src/main/resources/doctor_schedule.sql` for examples).

### Step 4 — Set environment variables

Windows PowerShell:
```powershell
$env:OPENAI_API_KEY  = "sk-..."          # required — chat model
$env:PINECONE_API_KEY = "your_key"       # required — RAG vector store
$env:DB_USERNAME = "root"                # optional, default: root
$env:DB_PASSWORD = "your_password"       # optional, default: 123456
```

### Step 5 — Initialise the knowledge base (first run only)

Run `testUploadKnowledgeLibrary` in `EmbeddingTest.java` to vectorise clinic documents into Pinecone. Ollama must be running for this step.

### Step 6 — Run the application

**Backend** (port 8080):
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

**Frontend** (port 5173):
```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` in your browser.

## Known Limitations

- **No authentication**: The system uses Codice Fiscale + name as patient identity. Session-level identity binding is planned for a future iteration.
- **Chat memory race condition**: `MongoChatMemoryStore` uses a read-modify-write pattern that is not atomic. In a concurrent multi-tab scenario, a message could theoretically be lost. A production fix would require enabling a MongoDB Replica Set and wrapping reads/writes in a transaction.
- **No summary memory**: Chat history beyond 40 messages is dropped (sliding window). LangChain4j 1.0.0-beta3 does not provide a built-in summary memory; a custom implementation would require an additional LLM call on each window overflow.
- **Rate limiter is in-memory**: The `RateLimitInterceptor` counter resets on each backend restart and is not shared across multiple instances. A Redis-backed implementation would be needed for horizontal scaling.

---

*Last updated: 2026-07*
