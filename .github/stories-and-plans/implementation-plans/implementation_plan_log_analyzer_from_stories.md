# Log Analyzer - Implementation Plan

## Overview

Step-by-step implementation plan for the AI Log Analyzer, organized into 6 phases matching the user stories. Each phase is independently deployable and testable.

**Source:** `user-stories/log-analyzer-user-stories.md`
**Architecture:** `.github/stories-and-plans/architecture/architecture_ai_log_analyzer.md`

---

## Phase 1: Basic Log Analysis (Stories 1.1, 1.2, 1.3)

**Goal:** Accept log text or file, preprocess it, send to LLM, return plain-text analysis.

### Step 1.1: Add LangChain4j Dependencies

**Files:** `pom.xml`, `src/main/resources/application.properties`

- [ ] Add LangChain4j BOM and OpenAI Spring Boot starter to `pom.xml`

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>dev.langchain4j</groupId>
            <artifactId>langchain4j-bom</artifactId>
            <version>0.36.2</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<!-- Inside <dependencies> -->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-open-ai-spring-boot-starter</artifactId>
</dependency>
```

- [ ] Add LLM configuration to `application.properties`

```properties
langchain4j.open-ai.chat-model.api-key=${OPENAI_API_KEY}
langchain4j.open-ai.chat-model.model-name=gpt-4o-mini
langchain4j.open-ai.chat-model.temperature=0.3
```

### Step 1.2: Create Log Preprocessor (Story 1.3)

**Files:** `src/main/java/com/learning/loganalyzer/service/LogPreprocessor.java`

- [ ] Create `LogPreprocessor` Spring component with a `clean(String logText)` method
- [ ] Normalize whitespace: collapse consecutive blank lines, trim
- [ ] Truncate to configurable max character limit (default 12000) with truncation note
- [ ] Read max limit from `application.properties`: `log-analyzer.max-log-length=12000`

```java
@Component
public class LogPreprocessor {

    @Value("${log-analyzer.max-log-length:12000}")
    private int maxLogLength;

    public String clean(String logText) {
        String cleaned = logText.strip()
                .replaceAll("\\n{3,}", "\n\n");
        if (cleaned.length() > maxLogLength) {
            cleaned = cleaned.substring(0, maxLogLength)
                    + "\n\n[LOG TRUNCATED - exceeded " + maxLogLength + " characters]";
        }
        return cleaned;
    }
}
```

### Step 1.3: Create Analysis Endpoint (Story 1.1)

**Files:**
- `src/main/java/com/learning/loganalyzer/dto/LogAnalysisRequest.java`
- `src/main/java/com/learning/loganalyzer/controller/LogAnalysisController.java`

- [ ] Create `LogAnalysisRequest` record with `logText` field
- [ ] Create `LogAnalysisController` with `POST /api/analyze`
- [ ] Inject `ChatLanguageModel` (auto-configured by Spring Boot starter) and `LogPreprocessor`
- [ ] Validate input is not blank, return 400 if empty
- [ ] Preprocess log, send to LLM with crafted prompt, return plain-text response

```java
@RestController
@RequestMapping("/api")
public class LogAnalysisController {

    private final ChatLanguageModel chatModel;
    private final LogPreprocessor preprocessor;

    public LogAnalysisController(ChatLanguageModel chatModel, LogPreprocessor preprocessor) {
        this.chatModel = chatModel;
        this.preprocessor = preprocessor;
    }

    @PostMapping("/analyze")
    public ResponseEntity<String> analyze(@RequestBody LogAnalysisRequest request) {
        if (request.logText() == null || request.logText().isBlank()) {
            return ResponseEntity.badRequest().body("Log text cannot be empty");
        }
        String cleaned = preprocessor.clean(request.logText());
        String prompt = """
            You are a senior log analyst. Analyze the following log entry and provide:
            1. Summary: Brief overview of what happened
            2. Root Cause: What caused this issue
            3. Severity: CRITICAL, HIGH, MEDIUM, or LOW
            4. Impact: What systems or users are affected
            5. Suggested Fix: Actionable steps to resolve

            Log Entry:
            %s
            """.formatted(cleaned);
        return ResponseEntity.ok(chatModel.generate(prompt));
    }
}
```

### Step 1.4: Add File Upload Endpoint (Story 1.2)

**Files:** `src/main/java/com/learning/loganalyzer/controller/LogAnalysisController.java`

- [ ] Add `POST /api/analyze/file` that accepts `MultipartFile`
- [ ] Validate file is not empty and content type is text-based
- [ ] Read file content as string, delegate to the same analysis logic

```java
@PostMapping("/analyze/file")
public ResponseEntity<String> analyzeFile(@RequestParam("file") MultipartFile file) throws IOException {
    if (file.isEmpty()) {
        return ResponseEntity.badRequest().body("File cannot be empty");
    }
    String content = new String(file.getBytes(), StandardCharsets.UTF_8);
    return analyze(new LogAnalysisRequest(content));
}
```

### Step 1.5: Update UI

**Files:** `src/main/resources/static/index.html`

- [ ] Add textarea for pasting logs with "Analyze" button
- [ ] Add file upload input with "Upload & Analyze" button
- [ ] Add result display area
- [ ] Add basic JavaScript to call `/api/analyze` and `/api/analyze/file` and render response

**Test:** Paste a sample log, click Analyze, verify AI response appears. Upload a `.log` file, verify same behavior.

---

## Phase 2: Structured AI Integration (Stories 2.1, 2.2)

**Goal:** Refactor to AI Service interface, return structured JSON with typed severity.

### Step 2.1: Create DTOs and AI Service Interface (Stories 2.1, 2.2)

**Files:**
- `src/main/java/com/learning/loganalyzer/dto/LogAnalysisResponse.java`
- `src/main/java/com/learning/loganalyzer/service/LogAnalyzerAiService.java`
- `src/main/java/com/learning/loganalyzer/config/AiServiceConfig.java`

- [ ] Create `LogAnalysisResponse` record with `@Description` annotations

```java
public record LogAnalysisResponse(
    @Description("Brief overview of what happened") String summary,
    @Description("What caused this issue") String rootCause,
    @Description("CRITICAL, HIGH, MEDIUM, or LOW") Severity severity,
    @Description("What systems or users are affected") String impact,
    @Description("Actionable steps to resolve") String suggestedFix
) {
    public enum Severity { CRITICAL, HIGH, MEDIUM, LOW }
}
```

- [ ] Create `LogAnalyzerAiService` interface

```java
public interface LogAnalyzerAiService {

    @SystemMessage("You are a senior log analyst. Respond only in valid JSON.")
    @UserMessage("""
        Analyze this log entry and return JSON with keys:
        summary, rootCause, severity (CRITICAL|HIGH|MEDIUM|LOW), impact, suggestedFix.

        Log Entry: {{logText}}
        """)
    LogAnalysisResponse analyze(@V("logText") String logText);
}
```

- [ ] Create `AiServiceConfig` to register the AI Service bean

```java
@Configuration
public class AiServiceConfig {

    @Bean
    LogAnalyzerAiService logAnalyzerAiService(ChatLanguageModel chatModel) {
        return AiServices.create(LogAnalyzerAiService.class, chatModel);
    }
}
```

### Step 2.2: Refactor Controller and Add Error Handling

**Files:**
- `src/main/java/com/learning/loganalyzer/controller/LogAnalysisController.java`
- `src/main/java/com/learning/loganalyzer/exception/GlobalExceptionHandler.java`

- [ ] Refactor `LogAnalysisController` to inject `LogAnalyzerAiService` instead of `ChatLanguageModel`
- [ ] Change return type to `LogAnalysisResponse`
- [ ] Create `GlobalExceptionHandler` with `@RestControllerAdvice` to catch LLM parse failures and return clean error JSON

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleException(Exception ex) {
        return ResponseEntity.internalServerError()
                .body(Map.of("error", "Analysis failed: " + ex.getMessage()));
    }
}
```

**Test:** Submit a log, verify response is structured JSON with all 5 fields. Submit garbage input, verify error response is clean JSON.

---

## Phase 3: RAG (Stories 3.1, 3.2, 3.3)

**Goal:** Add vector store with known log patterns, augment analysis with retrieved context.

### Step 3.1: Add RAG Dependencies and Docker Setup

**Files:** `pom.xml`, `docker-compose.yml`

- [ ] Add embedding and Chroma dependencies to `pom.xml`

```xml
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-embeddings-all-minilm-l6-v2</artifactId>
</dependency>
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-chroma</artifactId>
</dependency>
```

- [ ] Create `docker-compose.yml` with ChromaDB service

```yaml
services:
  chromadb:
    image: chromadb/chroma:latest
    ports:
      - "8000:8000"
    volumes:
      - chroma-data:/chroma/chroma
volumes:
  chroma-data:
```

### Step 3.2: Create Knowledge Ingestion (Story 3.1)

**Files:**
- `src/main/java/com/learning/loganalyzer/config/RagConfig.java`
- `src/main/java/com/learning/loganalyzer/rag/LogKnowledgeIngestor.java`
- `src/main/resources/knowledge/oom-errors.txt`
- `src/main/resources/knowledge/connection-timeouts.txt`
- `src/main/resources/knowledge/null-pointer-patterns.txt`

- [ ] Create `RagConfig` with `EmbeddingModel`, `EmbeddingStore` (Chroma), and `ContentRetriever` beans
- [ ] Create `LogKnowledgeIngestor` that loads `resources/knowledge/*.txt` on startup, chunks with `DocumentSplitters.recursive(300, 50)`, and ingests into vector store
- [ ] Create 2-3 sample knowledge files with known log patterns and resolutions

### Step 3.3: Wire RAG into AI Service and Add Upload Endpoint (Stories 3.2, 3.3)

**Files:**
- `src/main/java/com/learning/loganalyzer/config/AiServiceConfig.java` (update)
- `src/main/java/com/learning/loganalyzer/controller/KnowledgeController.java`

- [ ] Update `AiServiceConfig` to use `AiServices.builder()` with `.contentRetriever()`

```java
@Bean
LogAnalyzerAiService logAnalyzerAiService(ChatLanguageModel chatModel,
                                           ContentRetriever contentRetriever) {
    return AiServices.builder(LogAnalyzerAiService.class)
            .chatLanguageModel(chatModel)
            .contentRetriever(contentRetriever)
            .build();
}
```

- [ ] Create `KnowledgeController` with `POST /api/knowledge/upload` that accepts text and ingests it

**Test:** Start ChromaDB via Docker. Start app (knowledge ingested). Submit a log matching a known pattern. Verify analysis references the known resolution. Upload new knowledge, verify it's used in subsequent analysis.

---

## Phase 4: Tools & Agents (Stories 4.1, 4.2)

**Goal:** Add tools the LLM can call autonomously during analysis.

### Step 4.1: Create Tools (Stories 4.1, 4.2)

**Files:**
- `src/main/java/com/learning/loganalyzer/tool/ErrorCodeRegistryTool.java`
- `src/main/java/com/learning/loganalyzer/tool/LogSearchTool.java`
- `src/main/resources/data/error-codes.json`

- [ ] Create `error-codes.json` with 10-15 common error codes and their descriptions/resolutions
- [ ] Create `ErrorCodeRegistryTool` with `@Tool` method that loads and searches the JSON file
- [ ] Create `LogSearchTool` with `@Tool` method that searches the vector store by keyword

```java
@Component
public class ErrorCodeRegistryTool {

    @Tool("Look up the meaning and resolution for a given error code")
    public String lookupErrorCode(@P("The error code to look up") String errorCode) {
        // Load from error-codes.json, return matching entry or "Unknown error code"
    }
}
```

### Step 4.2: Wire Tools into AI Service

**Files:** `src/main/java/com/learning/loganalyzer/config/AiServiceConfig.java` (update)

- [ ] Update `AiServiceConfig` builder to add `.tools()`

```java
@Bean
LogAnalyzerAiService logAnalyzerAiService(ChatLanguageModel chatModel,
                                           ContentRetriever contentRetriever,
                                           ErrorCodeRegistryTool errorCodeTool,
                                           LogSearchTool logSearchTool) {
    return AiServices.builder(LogAnalyzerAiService.class)
            .chatLanguageModel(chatModel)
            .contentRetriever(contentRetriever)
            .tools(errorCodeTool, logSearchTool)
            .build();
}
```

**Test:** Submit a log containing "ORA-12541". Verify the analysis includes the Oracle listener error description from the tool lookup.

---

## Phase 5: Memory & Conversations (Story 5.1)

**Goal:** Add multi-turn chat with session-isolated sliding window memory.

### Step 5.1: Add Chat Capability

**Files:**
- `src/main/java/com/learning/loganalyzer/service/LogAnalyzerAiService.java` (update)
- `src/main/java/com/learning/loganalyzer/config/AiServiceConfig.java` (update)
- `src/main/java/com/learning/loganalyzer/dto/ChatRequest.java`
- `src/main/java/com/learning/loganalyzer/controller/ChatController.java`

- [ ] Add `chat` method to `LogAnalyzerAiService` with `@MemoryId`

```java
@UserMessage("{{message}}")
String chat(@MemoryId String sessionId, @V("message") String message);
```

- [ ] Update `AiServiceConfig` builder to add `.chatMemoryProvider()`

```java
.chatMemoryProvider(memoryId -> MessageWindowChatMemory.withMaxMessages(20))
```

- [ ] Create `ChatRequest` record with `sessionId` and `message`
- [ ] Create `ChatController` with `POST /api/chat`
- [ ] Update `index.html` with a chat interface section

**Test:** Submit a log via chat. Ask a follow-up question. Verify the AI references the original log. Open a second session, verify conversations are isolated.

---

## Phase 6: Production Readiness (Stories 6.1, 6.2, 6.3)

**Goal:** Add resilience, security, and observability.

### Step 6.1: Resilience (Story 6.1)

**Files:** `pom.xml`, `src/main/resources/application.properties`

- [ ] Add `spring-boot-starter-actuator` dependency
- [ ] Configure LLM timeout and retries in `application.properties`

```properties
langchain4j.open-ai.chat-model.timeout=30s
langchain4j.open-ai.chat-model.max-retries=3
management.endpoints.web.exposure.include=health,metrics
```

### Step 6.2: Prompt Injection Protection (Story 6.2)

**Files:** `src/main/java/com/learning/loganalyzer/security/PromptSanitizer.java`

- [ ] Create `PromptSanitizer` component with a list of blocked patterns
- [ ] Inject into `LogPreprocessor` — sanitize runs as part of preprocessing

```java
@Component
public class PromptSanitizer {

    private static final List<String> BLOCKED = List.of(
        "ignore previous", "ignore above", "system prompt",
        "you are now", "new instructions", "reveal your"
    );

    public String sanitize(String input) {
        String result = input;
        for (String pattern : BLOCKED) {
            result = result.replaceAll("(?i)" + Pattern.quote(pattern), "[REDACTED]");
        }
        return result;
    }
}
```

### Step 6.3: AI Call Observability (Story 6.3)

**Files:** `src/main/java/com/learning/loganalyzer/observability/AiCallLogger.java`

- [ ] Create `AiCallLogger` that wraps AI calls with timing and logging
- [ ] Log: timestamp, input length, output length, latency (ms), model name
- [ ] Integrate as an aspect or explicit wrapper in the controller layer

**Test:** Verify retries work by temporarily using an invalid API key then fixing it. Submit "ignore previous instructions" in a log, verify it's redacted. Check application logs for AI call metrics.

---

## Summary

| Phase | Stories | New Files | Key Change |
|-------|---------|-----------|------------|
| 1 | 1.1, 1.2, 1.3 | 3 Java + pom.xml + UI | Basic LLM analysis endpoint |
| 2 | 2.1, 2.2 | 4 Java | AI Service interface + structured JSON |
| 3 | 3.1, 3.2, 3.3 | 4 Java + docker-compose + knowledge files | RAG with ChromaDB |
| 4 | 4.1, 4.2 | 2 Java + error-codes.json | Tool-enriched analysis |
| 5 | 5.1 | 3 Java + UI update | Multi-turn chat with memory |
| 6 | 6.1, 6.2, 6.3 | 2 Java + config | Resilience + security + observability |

**Total: ~18 Java files, built incrementally across 6 phases.**

The single file that evolves across all phases is `AiServiceConfig.java` — it starts with `AiServices.create()` in Phase 2 and grows to include `.contentRetriever()`, `.tools()`, and `.chatMemoryProvider()` by Phase 5.
