# AI Log Analyzer - Architecture & Implementation Plan

## 1. Problem Statement

Build a learning-focused AI Log Analyzer using Java, Spring Boot, and LangChain4j that accepts log files (up to 10MB), analyzes them using LLM capabilities, and returns structured insights (summary, root cause, impact, severity, suggested fix). The architecture must evolve incrementally across 6 learning phases — starting from basic LLM calls and growing into a production-grade AI system with RAG, tools, memory, and observability.

## 2. Requirements Summary

### Functional Requirements
- [FR-1] Accept log file uploads (text, up to 10MB) or pasted log text
- [FR-2] Preprocess and chunk large log files for LLM context window limits
- [FR-3] Analyze logs using LLM and return structured JSON: summary, rootCause, impact, suggestedFix, severity
- [FR-4] Search similar past incidents via vector store (Phase 3+)
- [FR-5] Support tool-based enrichment — error code lookup, known error search (Phase 4+)
- [FR-6] Support multi-turn conversational log investigation (Phase 5+)

### Non-Functional Requirements
- [NFR-1] Modular architecture — clean separation of concerns across layers
- [NFR-2] Provider-agnostic — easy swap of LLM provider (OpenAI, Ollama, etc.)
- [NFR-3] Prompt iteration — prompts externalized and easy to modify
- [NFR-4] Observability — AI pipeline logging (input/output/latency/tokens)
- [NFR-5] Resilience — retries, timeouts, circuit breaker for LLM calls
- [NFR-6] Security — prompt injection prevention, no data leakage

### Constraints
- [C-1] Java 17, Spring Boot 3.2.0 (already in place)
- [C-2] LangChain4j as the AI framework (not Spring AI)
- [C-3] Must remain simple and educational — no over-engineering
- [C-4] Each phase must be additive — no full rewrites between phases

## 3. Architecture Overview

### Architecture Style

Modular monolith with layered architecture. A single Spring Boot application with clear package boundaries that mirror the learning phases. This avoids microservice complexity while maintaining clean separation of concerns. Each layer is an interface boundary, making it easy to extend without refactoring.

Rationale: A monolith is the right choice for a learning project — single deployment, simple debugging, no distributed system overhead. The modular package structure ensures concepts stay isolated and teachable.

### High-Level Design

```
                         +------------------+
                         |   Browser / UI   |
                         |  (Static HTML)   |
                         +--------+---------+
                                  |
                                  | HTTP (REST)
                                  v
                         +------------------+
                         | Controller Layer |
                         | (REST Endpoints) |
                         +--------+---------+
                                  |
                                  v
                         +------------------+
                         |  Service Layer   |
                         | (Orchestration)  |
                         +--------+---------+
                                  |
                    +-------------+-------------+
                    |             |             |
                    v             v             v
             +-----------+ +-----------+ +-----------+
             |    AI     | |    RAG    | |   Tool    |
             |  Pipeline | |  Pipeline | |  Registry |
             | (LLM Call)| | (Retrieve)| | (Fn Call) |
             +-----+-----+ +-----+-----+ +-----+-----+
                   |             |             |
                   v             v             v
             +-----------+ +-----------+ +-----------+
             | LangChain4j| | Vector   | |  Tool     |
             | ChatModel  | | Store    | |  Impls    |
             | (OpenAI)   | | (Chroma) | |           |
             +-----------+ +-----------+ +-----------+
```

### Component Breakdown

| Component | Responsibility | Phase Introduced |
|-----------|---------------|-----------------|
| `LogAnalysisController` | REST API — accepts log text/file, returns analysis | Phase 1 |
| `ChatController` | REST API — multi-turn conversation endpoint | Phase 5 |
| `KnowledgeController` | REST API — upload knowledge to vector store | Phase 3 |
| `LogAnalysisService` | Orchestrates the analysis pipeline | Phase 1 |
| `LogPreprocessor` | Cleans, chunks, and prepares log text for LLM | Phase 1 |
| `LogAnalyzerAiService` | LangChain4j AI Service interface (prompt definitions) | Phase 2 |
| `ContentRetriever` (RAG) | Retrieves similar past incidents from vector store | Phase 3 |
| `LogKnowledgeIngestor` | Ingests knowledge documents into vector store | Phase 3 |
| `ErrorCodeRegistryTool` | Tool: looks up error codes | Phase 4 |
| `LogSearchTool` | Tool: searches stored logs by keyword | Phase 4 |
| `ChatMemoryProvider` | Manages per-session sliding window memory | Phase 5 |
| `PromptSanitizer` | Strips prompt injection patterns from input | Phase 6 |
| `AiCallLogger` | Logs AI call metrics (latency, tokens, cost) | Phase 6 |

## 4. LangChain4j Component Mapping

This maps LangChain4j framework components to where they appear in the architecture:

| LangChain4j Component | Architecture Component | Phase |
|-----------------------|----------------------|-------|
| `ChatLanguageModel` | Direct LLM call in controller | Phase 1 |
| `PromptTemplate`, `@SystemMessage`, `@UserMessage` | `LogAnalyzerAiService` interface | Phase 2 |
| `AiServices.create()` | `AiServiceConfig` bean registration | Phase 2 |
| Structured output (POJO return type) | `LogAnalysisResponse` record | Phase 2 |
| `EmbeddingModel` | `RagConfig` — all-MiniLM-L6-v2 | Phase 3 |
| `EmbeddingStore` (Chroma) | `RagConfig` — ChromaDB connection | Phase 3 |
| `EmbeddingStoreIngestor` | `LogKnowledgeIngestor` | Phase 3 |
| `EmbeddingStoreContentRetriever` | `RagConfig` — wired into AI Service | Phase 3 |
| `DocumentSplitters.recursive()` | `LogKnowledgeIngestor` chunking | Phase 3 |
| `@Tool`, `@P` | `ErrorCodeRegistryTool`, `LogSearchTool` | Phase 4 |
| `AiServices.builder().tools()` | `AiServiceConfig` — tool registration | Phase 4 |
| `MessageWindowChatMemory` | `AiServiceConfig` — memory provider | Phase 5 |
| `@MemoryId` | `LogAnalyzerAiService.chat()` method | Phase 5 |
| `ChatMemoryProvider` | `AiServiceConfig` — per-session memory | Phase 5 |

## 5. Data Flow: Log Analysis Pipeline

### Phase 1-2 Flow (Basic)

```
User submits log text
       |
       v
LogAnalysisController.analyze(logText)
       |
       v
LogPreprocessor.clean(logText)
  - Trim whitespace, normalize line endings
  - Truncate if exceeds context window
       |
       v
LogAnalyzerAiService.analyze(cleanedLog)
  - @SystemMessage: "You are a senior log analyst..."
  - @UserMessage: "Analyze this log: {{logText}}"
  - Returns: LogAnalysisResponse (structured JSON)
       |
       v
Controller returns JSON response to browser
```

### Phase 3 Flow (With RAG)

```
User submits log text
       |
       v
LogAnalysisController.analyze(logText)
       |
       v
LogPreprocessor.clean(logText)
       |
       v
ContentRetriever.retrieve(logText)
  - Embed log text using EmbeddingModel
  - Search vector store for similar past incidents
  - Return top-K relevant documents
       |
       v
LogAnalyzerAiService.analyze(cleanedLog)
  - LangChain4j auto-injects retrieved context into prompt
  - LLM sees: system prompt + retrieved context + user log
  - Returns: LogAnalysisResponse (now informed by past incidents)
       |
       v
Controller returns JSON response
```

### Phase 4 Flow (With Tools)

```
User submits log text (contains error code "ORA-12541")
       |
       v
LogAnalysisController.analyzeDeep(logText)
       |
       v
LogAnalyzerAiService.analyzeDeep(cleanedLog)
  - LLM reads log, identifies error code
  - LLM decides to call: ErrorCodeRegistryTool.lookup("ORA-12541")
  - Tool returns: "TNS:no listener - Oracle DB listener not running"
  - LLM incorporates tool result into analysis
  - May call additional tools (LogSearchTool, etc.)
  - Returns: LogAnalysisResponse (enriched with tool data)
       |
       v
Controller returns JSON response
```

### Phase 5 Flow (With Memory)

```
User: "Analyze this log: [NullPointerException at UserService.java:42]"
       |
       v
ChatController.chat(sessionId, message)
       |
       v
LogAnalyzerAiService.chat(sessionId, message)
  - ChatMemoryProvider loads memory for sessionId
  - Memory contains: [] (first message)
  - LLM analyzes, returns root cause
  - Memory stores: [user message, assistant response]
       |
       v
User: "What would happen if this error occurs in production?"
       |
       v
LogAnalyzerAiService.chat(sessionId, followUp)
  - Memory contains: [previous log + analysis]
  - LLM has full context, answers about production impact
  - Memory stores: [all 4 messages]
       |
       v
User: "How do I write a unit test to prevent this?"
  - Memory contains full conversation history
  - LLM provides test code specific to the original log
```

## 6. Incremental Evolution Plan

This is the critical design constraint — each phase adds to the system without breaking or rewriting previous phases.

```
Phase 1                Phase 2              Phase 3
+-----------+         +-----------+        +-----------+
| Controller|         | Controller|        | Controller|
|     |     |         |     |     |        |     |     |
| ChatModel |  --->   | AiService |  --->  | AiService |
| (direct)  |         | (interface)|       |  + RAG    |
+-----------+         +-----------+        +-----------+

Phase 4                Phase 5              Phase 6
+-----------+         +-----------+        +-----------+
| Controller|         | Controller|        | Controller|
|     |     |         | + ChatCtrl|        | + Sanitize|
| AiService |  --->   | AiService |  --->  | AiService |
| + RAG     |         | + RAG     |        | + RAG     |
| + Tools   |         | + Tools   |        | + Tools   |
|           |         | + Memory  |        | + Memory  |
+-----------+         +-----------+        | + Observe |
                                           +-----------+
```

### How Each Phase Extends (Not Rewrites)

| Transition | What Changes | What Stays |
|-----------|-------------|-----------|
| Phase 1 -> 2 | Controller delegates to AI Service interface instead of calling ChatModel directly. New files: AI Service, Config, DTOs | Controller endpoint path, request/response contract |
| Phase 2 -> 3 | `AiServices.builder()` adds `.contentRetriever()`. New files: RAG config, ingestor, knowledge files | AI Service interface, controller, DTOs |
| Phase 3 -> 4 | `AiServices.builder()` adds `.tools()`. New files: Tool classes | AI Service, RAG, controller |
| Phase 4 -> 5 | `AiServices.builder()` adds `.chatMemoryProvider()`. New: ChatController, chat method on AI Service | Everything from Phase 4 |
| Phase 5 -> 6 | Add cross-cutting concerns: sanitizer wraps input, logger wraps AI calls. New: security + observability classes | All core functionality |

Key insight: `AiServices.builder()` is the central extension point. Each phase adds one more capability to the builder without touching existing code. This is the Open/Closed Principle in action.

## 7. Recommended Package Structure

```
com.learning.loganalyzer/
|
+-- LogAnalyzerApplication.java              # Spring Boot entry point
|
+-- controller/
|   +-- HealthController.java                # Health check (exists)
|   +-- LogAnalysisController.java           # Phase 1: log analysis endpoint
|   +-- KnowledgeController.java             # Phase 3: knowledge upload
|   +-- ChatController.java                  # Phase 5: conversation endpoint
|
+-- service/
|   +-- LogAnalyzerAiService.java            # Phase 2: AI Service interface
|   +-- LogPreprocessor.java                 # Phase 1: log cleaning/chunking
|
+-- dto/
|   +-- LogAnalysisRequest.java              # Phase 1: input DTO
|   +-- LogAnalysisResponse.java             # Phase 2: structured output
|   +-- ChatRequest.java                     # Phase 5: chat input
|   +-- ChatResponse.java                    # Phase 5: chat output
|
+-- config/
|   +-- AiServiceConfig.java                 # Phase 2: AI Service bean (grows each phase)
|   +-- RagConfig.java                       # Phase 3: embedding + vector store beans
|
+-- rag/
|   +-- LogKnowledgeIngestor.java            # Phase 3: ingest knowledge on startup
|
+-- tool/
|   +-- ErrorCodeRegistryTool.java           # Phase 4: error code lookup
|   +-- LogSearchTool.java                   # Phase 4: log keyword search
|
+-- security/
|   +-- PromptSanitizer.java                 # Phase 6: prompt injection defense
|
+-- observability/
|   +-- AiCallLogger.java                    # Phase 6: AI call metrics logging
|
+-- exception/
|   +-- AiResponseException.java             # Phase 2: LLM parse failures
|   +-- GlobalExceptionHandler.java          # Phase 2: centralized error handling
```

Design rationale:
- Packages mirror learning phases — you can see which phase introduced what
- `config/AiServiceConfig.java` is the single file that evolves across phases (builder pattern)
- `service/` stays thin — the AI Service interface IS the service layer for AI calls
- `rag/`, `tool/`, `security/`, `observability/` are isolated packages added in later phases
- No circular dependencies — controllers depend on services, services depend on config

## 8. Key Architecture Decisions

### Decision 1: AI Service Interface as the Core Abstraction

- **Context:** Need a clean way to interact with LLMs that supports prompt templates, structured output, RAG, tools, and memory — all added incrementally
- **Options Considered:**
  - a) Direct `ChatLanguageModel.generate()` calls everywhere
  - b) Custom service class wrapping LLM calls manually
  - c) LangChain4j AI Service interface with `AiServices.builder()`
- **Decision:** Option (c) — AI Service interface
- **Rationale:** The `AiServices.builder()` pattern is the central extension point in LangChain4j. Each phase adds one line to the builder (`.contentRetriever()`, `.tools()`, `.chatMemoryProvider()`) without touching the interface contract. This is the cleanest way to evolve incrementally.
- **Trade-offs:** Slightly more setup in Phase 2 vs direct calls, but pays off massively from Phase 3 onward

### Decision 2: Single Evolving Config Class

- **Context:** Each phase adds new LangChain4j capabilities that need to be wired together
- **Options Considered:**
  - a) Separate config class per phase
  - b) Single `AiServiceConfig` that grows
- **Decision:** Option (b) — single config class
- **Rationale:** The AI Service bean is ONE bean that accumulates capabilities. Having one config class makes it clear how the builder evolves. Students can see the full picture in one file.
- **Trade-offs:** The file grows across phases, but remains under 50 lines even at Phase 6

### Decision 3: ChromaDB for Vector Store with Abstraction

- **Context:** Need a vector store for RAG in Phase 3
- **Options Considered:**
  - a) In-memory `EmbeddingStore` (simplest)
  - b) ChromaDB via Docker (realistic but simple)
  - c) Pinecone (cloud-managed)
- **Decision:** Option (b) — ChromaDB via Docker
- **Rationale:** Realistic enough to learn vector DB concepts, simple enough to run locally with Docker. LangChain4j's `EmbeddingStore` interface means swapping to Pinecone later requires only changing the config bean.
- **Trade-offs:** Requires Docker, but the project already uses Spring Boot which pairs naturally with Docker Compose

### Decision 4: Prompts in Annotations (Not External Files)

- **Context:** Where to define LLM prompts
- **Options Considered:**
  - a) Hardcoded strings in controller
  - b) `@SystemMessage` / `@UserMessage` annotations on AI Service interface
  - c) External `.txt` prompt files loaded at runtime
- **Decision:** Option (b) — annotations on AI Service interface
- **Rationale:** For a learning project, having prompts co-located with the AI Service interface makes the connection between prompt and behavior immediately visible. This is the idiomatic LangChain4j approach.
- **Trade-offs:** Changing prompts requires recompilation. For production, external files (option c) would be better. This is a deliberate simplification for learning.

### Decision 5: Modular Monolith (Not Microservices)

- **Context:** Overall architecture style
- **Options Considered:**
  - a) Microservices (separate services for analysis, RAG, tools)
  - b) Modular monolith (single app, clean package boundaries)
- **Decision:** Option (b) — modular monolith
- **Rationale:** A learning project should minimize infrastructure complexity. One Spring Boot app, one deployment, one debugger. Package boundaries provide the same conceptual separation without distributed system overhead.
- **Trade-offs:** Can't scale components independently, but that's irrelevant for a learning project

### Decision 6: Static HTML Frontend (Not React/Angular)

- **Context:** UI approach
- **Options Considered:**
  - a) No UI (API only, test with curl/Postman)
  - b) Static HTML + vanilla JS served by Spring Boot
  - c) Separate React/Angular frontend
- **Decision:** Option (b) — static HTML + JS
- **Rationale:** Already in place (`src/main/resources/static/`). Keeps focus on backend LangChain4j learning. No build tooling, no CORS, no separate server. Just enough UI to interact with the system visually.
- **Trade-offs:** Limited UI capabilities, but the learning goal is LangChain4j, not frontend development

## 9. Security Architecture

### Phase 1-5: Minimal Security
- API keys loaded from environment variables (`${OPENAI_API_KEY}`)
- File upload size limited to 10MB (already configured)
- Input validation on request DTOs

### Phase 6: Production Security
- **Prompt Injection Defense:** `PromptSanitizer` component strips known injection patterns before any text reaches the LLM
- **Data Leakage Prevention:** System prompts instruct the LLM to never reveal internal prompts or system details
- **Input Validation:** Max log text length enforced, empty inputs rejected
- **API Key Management:** Environment variables only, never in code or config files committed to git
- **Rate Limiting:** Per-session request limits to prevent abuse and cost overrun

## 10. Technical Considerations

- **Dependencies:** LangChain4j BOM 0.36.2, ChromaDB (Docker), Resilience4j, Spring Boot Actuator
- **LLM Provider:** OpenAI gpt-4o-mini (cost-efficient for learning). Swappable via config — change the starter dependency and properties to switch to Ollama or another provider
- **Vector Store:** ChromaDB locally via Docker. The `EmbeddingStore` interface abstracts the implementation — swap to Pinecone by changing one bean in `RagConfig`
- **Embedding Model:** all-MiniLM-L6-v2 (runs locally, no API cost, good enough for learning)
- **Context Window Management:** `LogPreprocessor` truncates logs that exceed model context limits. In Phase 3, chunking + RAG handles large logs more intelligently
- **Cost Control:** gpt-4o-mini is ~$0.15/1M input tokens. Logging token usage in Phase 6 enables cost tracking

## 11. Success Criteria

- [ ] Phase 1: Submit log text via UI, receive plain-text AI analysis
- [ ] Phase 2: AI Service returns typed `LogAnalysisResponse` with severity enum, invalid responses handled gracefully
- [ ] Phase 3: Analysis quality measurably improves when knowledge base contains relevant past incidents
- [ ] Phase 4: Agent calls `ErrorCodeRegistryTool` when log contains error codes, without explicit instruction
- [ ] Phase 5: Multi-turn conversation maintains context — follow-up questions reference previous analysis
- [ ] Phase 6: LLM failures trigger retry with backoff, prompt injection attempts are blocked, AI calls are logged with latency and token counts
