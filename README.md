# Clinica Smart Roma — AI Healthcare Booking Assistant

<p align="center">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.2.6-brightgreen" alt="Spring Boot">
  <img src="https://img.shields.io/badge/LangChain4j-1.0.0--beta3-orange" alt="LangChain4j">
  <img src="https://img.shields.io/badge/Vue-3.5-blue" alt="Vue 3">
  <img src="https://img.shields.io/badge/Java-17-red" alt="Java 17">
</p>

[**中文版**](#中文版) | [**English Version**](#english-version)

---

## 中文版

### 1. 项目概述

**Clinica Smart Roma** 是一款基于 **LangChain4j** 框架构建的全栈 AI 医疗助手，AI 人设为 "Dr. Smart"。项目模拟意大利本地诊所（Clinica Smart Roma）的真实就医流程，涵盖意大利医保体系细节：家庭医生转诊单（impegnativa）、Codice Fiscale 身份识别、mattina/pomeriggio 时段划分等。

项目融合了大语言模型（LLM）、检索增强生成（RAG）、工具调用（Function Calling）与流式响应，实现了从智能问诊到预约挂号的一站式线上医疗服务。

### 2. 核心功能

| 功能 | 说明 |
|------|------|
| **智能在线问诊** | 基于临床实践提供病因分析、治疗建议及就医时机判断 |
| **AI 分导诊** | 根据症状智能推荐就诊科室（心内科、皮肤科、骨科等） |
| **智能预约挂号** | 自然语言对话查询号源、收集患者信息完成预约；内置 impegnativa 提示 |
| **取消预约** | 对话式快速撤销已有预约，自动释放号源 |
| **实时排班查询** | 基于 `doctor_schedule` 排班表进行原子性号源校验，防止超额预约 |
| **多轮对话记忆** | MongoDB 持久化聊天记录（每个会话最多 20 条），支持用户间隔离 |
| **知识库 RAG** | 将诊所文档向量化存入 Pinecone，AI 回答时自动检索相关知识 |

### 3. 技术架构

```
前端 (Vue 3 + Vite)
    │  SSE 流式输出 (Axios onDownloadProgress)
    │  Vite Dev Proxy → /api/* → localhost:8080
    ▼
后端 (Spring Boot 3.2 + WebFlux)
    │  ClinicaSmartController  →  Flux<String> 流式响应
    │  ClinicaSmartAgent       →  @AiService (LangChain4j)
    ├─ RAG: Pinecone 向量检索 (nomic-embed-text)
    ├─ Tool: AppointmentTools  →  MySQL (预约 / 取消 / 查号)
    └─ Memory: MongoChatMemoryStore → MongoDB
```

**技术选型：**

| 层次 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.2.6 + WebFlux（`Flux<String>` 流式响应） |
| AI 框架 | LangChain4j 1.0.0-beta3（AI Service / RAG / Function Calling） |
| 前端框架 | Vue 3.5 + Element Plus + Vite 5 |
| 业务数据库 | MySQL 8.x（预约记录 + 医生排班） |
| 聊天记忆 | MongoDB 6.0（会话级 JSON 持久化） |
| 向量数据库 | Pinecone（知识库 RAG 检索） |
| 默认模型 | Ollama 本地部署：`deepseek-r1:1.5b`（对话）+ `nomic-embed-text`（向量） |
| 备选模型 | OpenAI `gpt-4o-mini`（配置文件一键切换） |
| ORM | MyBatis-Plus 3.5.11 |

### 4. 关键设计决策

**原子性预约（防超卖 & 防重复）**

`queryDepartment` 工具的号源查询基于 `doctor_schedule.booked_count` 字段，通过单条原子 SQL 同时完成"判断是否有号"和"占用名额"：

```sql
UPDATE doctor_schedule
SET booked_count = booked_count + 1
WHERE doctor_name=? AND department=? AND date=? AND time=? AND booked_count < capacity
```

受影响行数为 0 则返回"已满"，为 1 则成功。`bookAppointment` 工具在此之上加了 `@Transactional` 事务，配合 `appointment` 表的唯一索引，保证占号与插入预约记录的原子性——任一失败都会整体回滚。

**流式响应 + 聊天记忆**

后端 `ClinicaSmartAgent` 返回 `Flux<String>`，前端通过 Axios 的 `onDownloadProgress` 回调实时拼接 token，实现打字机效果。聊天记忆通过 `@MemoryId Long memoryId` 隔离，每个浏览器 session 独立存储于 MongoDB。

**多模型可插拔**

`application.properties` 中已预留 OpenAI 配置（注释状态），取消注释并设置 `OPENAI_API_KEY` 环境变量即可切换到云端模型，无需改动任何业务代码。

### 5. 项目结构

```
ClinicaSmart/
├── backend/
│   ├── src/main/java/.../
│   │   ├── assistant/        # LangChain4j AI Service 接口
│   │   ├── bean/             # 请求/响应 DTO
│   │   ├── config/           # Agent、RAG、聊天记忆配置
│   │   ├── controller/       # REST 控制器 + 全局异常处理
│   │   ├── entity/           # Appointment、DoctorSchedule 实体
│   │   ├── mapper/           # MyBatis-Plus Mapper
│   │   ├── service/          # 业务逻辑（含事务预约方法）
│   │   ├── store/            # MongoDB 聊天记忆存储
│   │   └── tools/            # Function Calling 工具（预约/取消/查号）
│   └── src/main/resources/
│       ├── application.properties
│       ├── doctor_schedule.sql   # 排班表建表 + 示例数据
│       └── xhaozhi-prompt-template.txt  # Dr. Smart 系统提示词
└── frontend/
    └── src/components/ChatWindow.vue   # 单页聊天界面（含 SSE 流式渲染）
```

### 6. 快速启动

#### 环境要求

- JDK 17+
- Apache Maven 3.6+
- Node.js 18+
- MySQL 8.x
- MongoDB 6.0（推荐 Docker）
- [Ollama](https://ollama.com/) 本地运行

#### 第一步：拉取本地模型

```bash
ollama pull deepseek-r1:1.5b
ollama pull nomic-embed-text
```

#### 第二步：启动 MongoDB（Docker）

```bash
docker run -d --name clinica-mongo -p 27017:27017 mongo:6.0
```

#### 第三步：初始化 MySQL 数据库

在 MySQL 中执行以下 SQL：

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

然后向 `doctor_schedule` 插入排班数据（参考 `backend/src/main/resources/doctor_schedule.sql`）。

#### 第四步：配置环境变量

```bash
# Pinecone（RAG 知识库，必须）
export PINECONE_API_KEY=your_pinecone_api_key

# MySQL（可选，默认 root/123456）
export DB_USERNAME=root
export DB_PASSWORD=your_password
```

Windows PowerShell：
```powershell
$env:PINECONE_API_KEY = "your_pinecone_api_key"
```

#### 第五步：知识库初始化（首次运行）

运行测试类 `EmbeddingTest`，将诊所文档向量化写入 Pinecone。

#### 第六步：启动服务

**后端**（端口 8080）：
```bash
cd backend
mvn spring-boot:run
```

**前端**（端口 5173）：
```bash
cd frontend
npm install
npm run dev
```

浏览器打开 `http://localhost:5173` 即可使用。

### 7. 已知限制

- **身份校验**：当前无登录体系，预约操作以 Codice Fiscale + 姓名作为身份凭证，未做会话级身份绑定，计划后续补充。
- **聊天记忆竞态**：MongoChatMemoryStore 的读-改-写操作非原子，多标签页极端场景下可能丢失消息。生产环境应启用 MongoDB Replica Set 并使用事务。
- **测试覆盖有限**：已覆盖核心预约流程（`AppointmentTools`、`bookWithCapacityCheck`）的单元测试，并发集成测试计划后续补充。

---

## English Version

### 1. Project Overview

**Clinica Smart Roma** is a full-stack AI medical assistant built with the **LangChain4j** framework, embodied as the virtual doctor "Dr. Smart". It simulates the real Italian healthcare booking workflow — including GP referrals (*impegnativa*), Codice Fiscale patient identification, and *mattina*/*pomeriggio* time-slot conventions.

The system integrates Large Language Models (LLM), Retrieval-Augmented Generation (RAG), Function Calling, and streaming responses to deliver an end-to-end online service covering consultation, triage, and appointment management.

### 2. Key Features

| Feature | Description |
|---------|-------------|
| **AI Medical Consultation** | Evidence-based advice on symptoms, causes, treatment options, and when to seek care |
| **Intelligent Triage** | Recommends the most appropriate department based on patient symptoms |
| **Smart Appointment Booking** | Natural-language booking flow with *impegnativa* awareness and Codice Fiscale collection |
| **Appointment Cancellation** | Conversational cancellation with automatic slot release |
| **Real-time Schedule Availability** | Atomic capacity checking against the `doctor_schedule` table — no overbooking |
| **Contextual Memory** | MongoDB-persisted chat history (up to 20 messages per session) with per-user isolation |
| **RAG Knowledge Base** | Clinic documents vectorised into Pinecone; retrieved at query time to ground AI responses |

### 3. Technical Architecture

```
Frontend (Vue 3 + Vite)
    │  SSE streaming via Axios onDownloadProgress
    │  Vite Dev Proxy  →  /api/*  →  localhost:8080
    ▼
Backend (Spring Boot 3.2 + WebFlux)
    │  ClinicaSmartController  →  Flux<String> streaming response
    │  ClinicaSmartAgent       →  @AiService (LangChain4j)
    ├─ RAG:    Pinecone vector retrieval  (nomic-embed-text embeddings)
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
| Default models | Ollama local: `deepseek-r1:1.5b` (chat) + `nomic-embed-text` (embeddings) |
| Optional models | OpenAI `gpt-4o-mini` (one-line config switch) |
| ORM | MyBatis-Plus 3.5.11 |

### 4. Key Design Decisions

**Atomic Booking — No Overbooking, No Duplicates**

Slot availability is enforced at the database level, not the application level. A single atomic SQL statement both checks and claims a slot:

```sql
UPDATE doctor_schedule
SET booked_count = booked_count + 1
WHERE doctor_name=? AND department=? AND date=? AND time=? AND booked_count < capacity
```

Zero affected rows means the slot is full; one affected row means the claim succeeded. The `bookAppointment` tool wraps this claim together with the `appointment` INSERT inside a `@Transactional` method — if the INSERT hits the unique index (duplicate booking), the whole transaction rolls back automatically, releasing the claimed slot.

**Streaming Responses + Chat Memory**

`ClinicaSmartAgent.chat()` returns `Flux<String>`. The frontend uses Axios's `onDownloadProgress` callback to accumulate tokens in real time, producing a typewriter effect. Chat memory is keyed by `@MemoryId Long memoryId`, stored in MongoDB, and isolated per browser session.

**Pluggable Model Providers**

The `application.properties` file includes commented-out OpenAI configuration. Switching to the cloud model only requires setting `OPENAI_API_KEY` and uncommenting two configuration blocks — no code changes needed.

### 5. Project Structure

```
ClinicaSmart/
├── backend/
│   ├── src/main/java/.../
│   │   ├── assistant/        # LangChain4j @AiService interfaces
│   │   ├── bean/             # Request/response DTOs
│   │   ├── config/           # Agent, RAG, and chat memory configuration
│   │   ├── controller/       # REST controllers + global exception handler
│   │   ├── entity/           # Appointment, DoctorSchedule entities
│   │   ├── mapper/           # MyBatis-Plus mappers
│   │   ├── service/          # Business logic (incl. transactional booking)
│   │   ├── store/            # MongoDB chat memory store
│   │   └── tools/            # Function Calling tools (book / cancel / query)
│   └── src/main/resources/
│       ├── application.properties
│       ├── doctor_schedule.sql        # Schedule table DDL + sample data
│       └── xhaozhi-prompt-template.txt  # Dr. Smart system prompt
└── frontend/
    └── src/components/ChatWindow.vue  # Single-page chat UI with SSE rendering
```

### 6. Quick Start

#### Prerequisites

- JDK 17+
- Apache Maven 3.6+
- Node.js 18+
- MySQL 8.x
- MongoDB 6.0 (Docker recommended)
- [Ollama](https://ollama.com/) installed locally

#### Step 1 — Pull local models

```bash
ollama pull deepseek-r1:1.5b
ollama pull nomic-embed-text
```

#### Step 2 — Start MongoDB (Docker)

```bash
docker run -d --name clinica-mongo -p 27017:27017 mongo:6.0
```

#### Step 3 — Initialise MySQL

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

#### Step 4 — Set environment variables

```bash
# Pinecone (required for RAG)
export PINECONE_API_KEY=your_pinecone_api_key

# MySQL credentials (optional — defaults to root/123456)
export DB_USERNAME=root
export DB_PASSWORD=your_password
```

Windows PowerShell:
```powershell
$env:PINECONE_API_KEY = "your_pinecone_api_key"
```

#### Step 5 — Initialise the knowledge base (first run only)

Run the `EmbeddingTest` test class to vectorise clinic documents into Pinecone.

#### Step 6 — Run the application

**Backend** (port 8080):
```bash
cd backend
mvn spring-boot:run
```

**Frontend** (port 5173):
```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` in your browser.

### 7. Known Limitations

- **No authentication**: The system uses Codice Fiscale + name as patient identity. Session-level identity binding is planned for a future iteration.
- **Chat memory race condition**: `MongoChatMemoryStore` uses a read-modify-write pattern that is not atomic. In a concurrent multi-tab scenario, a message could theoretically be lost. A production fix would require enabling a MongoDB Replica Set and wrapping reads/writes in a transaction.
- **Limited test coverage**: Unit tests cover the core booking flow (`AppointmentTools`, `bookWithCapacityCheck`). A concurrent integration test to validate atomic slot-claiming under load is planned.

---

*Last updated: 2026-07*
