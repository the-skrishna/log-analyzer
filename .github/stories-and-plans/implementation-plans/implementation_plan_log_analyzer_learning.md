# Log Analyzer - Learning-Aligned Implementation Plan

## Overview

Build an AI-powered log analyzer application incrementally using LangChain4j, where each phase maps directly to the learning plan topics. The application will accept log entries (paste or file upload), analyze them using LLM capabilities, store knowledge for RAG-based lookup, support multi-turn conversations, and run with production-grade reliability.

## Current State

- Spring Boot 3.2.0 project with Java 17
- Health endpoint at `GET /api/health`
- Static HTML landing page
- File upload configured (10MB max)
- No LangChain4j dependencies yet

## Architecture

```
Browser (HTML/JS) --> Spring Boot REST API --> LangChain4j AI Services --> OpenAI/Ollama LLM
                                                    |
                                              Vector Store (ChromaDB)
                                                    |
                                              Embedded Log Knowledge Base
```

---

## Phase 1: LLM Fundamentals & Basic AI Integration (Days 1-3)

**Learning Topics Covered:**
- LLM Fundamentals: tokens, context window, next-token prediction
- LLM Parameters: temperature, top-p, hallucination
- Prompt Engineering: instruction prompts, role prompts, formatting
- Prompt Design for logs: root cause, impact, fix

**What Gets Built:**
A basic endpoint that accepts a log entry as text and returns an AI-generated analysis (root cause, severity, impact, suggested fix) using a direct LLM call with a crafted prompt.

**Files:**
- `pom.xml` (add LangChain4j dependencies)
- `src/main/resources/application.properties` (LLM config)
- `src/main/java/com/learning/loganalyzer/controller/LogAnalysisController.java`
- `src/main/java/com/learning/loganalyzer/dto/LogAnalysisRequest.java`
- `src/main/java/com/learning/loganalyzer/dto/LogAnalysisResponse.java`
- `src/main/resources/static/index.html` (add log input form)

### Phase 1.1: Add LangChain4j Dependencies and LLM Configuration

**Coding Tasks:**
- [ ] Add LangChain4j BOM and OpenAI dependency to `pom.xml`
- [ ] Configure API key, model name, temperature, and top-p in `application.properties`
- [ ] Verify the application starts with new dependencies

**Key code changes:**

```xml
<!-- pom.xml additions -->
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

<dependencies>
    <dependency>
        <groupId>dev.langchain4j</groupId>
        <artifactId>langchain4j-open-ai-spring-boot-starter</artifactId>
    </dependency>
    <dependency>
        <groupId>dev.langchain4j</groupId>
        <artifactId>langchain4j-spring-boot-starter</artifactId>
    </dependency>
</dependencies>
```

```properties
# application.properties
langchain4j.open-ai.chat-model.api-key=${OPENAI_API_KEY}
langchain4j.open-ai.chat-model.model-name=gpt-4o-mini
langchain4j.open-ai.chat-model.temperature=0.3
langchain4j.open-ai.chat-model.top-p=0.9
```

**LangChain4j Concepts Applied:**
- Understanding token limits and context window via model configuration
- Configuring temperature (low = deterministic for log analysis) and top-p
- Observing how parameter changes affect output quality and hallucination

### Phase 1.2: Build the Log Analysis Endpoint with Prompt Engineering

**Coding Tasks:**
- [ ] Create `LogAnalysisRequest` DTO with a `logText` field
- [ ] Create `LogAnalysisResponse` DTO with `rootCause`, `severity`, `impact`, `suggestedFix` fields
- [ ] Create `LogAnalysisController` with `POST /api/analyze` endpoint
- [ ] Craft a system prompt that assigns the LLM the role of a senior log analyst
- [ ] Craft a user prompt template that formats the log entry with clear instructions for structured output
- [ ] Call `ChatLanguageModel` directly and parse the response
- [ ] Update `index.html` with a textarea form to submit logs and display results

**Key code changes:**

```java
// LogAnalysisController.java
@RestController
@RequestMapping("/api")
public class LogAnalysisController {

    private final ChatLanguageModel chatModel;

    public LogAnalysisController(ChatLanguageModel chatModel) {
        this.chatModel = chatModel;
    }

    @PostMapping("/analyze")
    public String analyze(@RequestBody LogAnalysisRequest request) {
        String prompt = """
            You are a senior log analyst. Analyze the following log entry and provide:
            1. Root Cause: What caused this issue
            2. Severity: CRITICAL, HIGH, MEDIUM, or LOW
            3. Impact: What systems or users are affected
            4. Suggested Fix: Actionable steps to resolve

            Log Entry:
            %s
            """.formatted(request.logText());
        return chatModel.generate(prompt);
    }
}
```

**LangChain4j Concepts Applied:**
- Direct `ChatLanguageModel` usage (simplest LLM interaction)
- Role-based prompting (system role = log analyst)
- Instruction prompting (numbered output format)
- Prompt design specifically for log analysis (root cause, impact, fix)

**Experiment Tasks (Learning Reinforcement):**
- [ ] Try different temperature values (0.1 vs 0.9) and observe output consistency
- [ ] Test with ambiguous logs to observe hallucination behavior
- [ ] Compare outputs with and without the role prompt

---

## Phase 2: LangChain4j Core & Clean Architecture (Days 4-6)

**Learning Topics Covered:**
- ChatLanguageModel and PromptTemplate
- AI Services (interface-driven AI)
- System vs User prompts
- Structured output (JSON responses)
- Handling invalid LLM responses

**What Gets Built:**
Refactor the direct LLM call into a clean AI Service interface with proper prompt templates, structured JSON output parsing, and error handling for malformed LLM responses.

**Files:**
- `src/main/java/com/learning/loganalyzer/service/LogAnalyzerAiService.java`
- `src/main/java/com/learning/loganalyzer/dto/LogAnalysisResponse.java` (update)
- `src/main/java/com/learning/loganalyzer/controller/LogAnalysisController.java` (refactor)
- `src/main/java/com/learning/loganalyzer/config/AiServiceConfig.java`
- `src/main/java/com/learning/loganalyzer/exception/AiResponseException.java`
- `src/main/java/com/learning/loganalyzer/exception/GlobalExceptionHandler.java`

### Phase 2.1: AI Service Interface with PromptTemplate

**Coding Tasks:**
- [ ] Create `LogAnalyzerAiService` interface with `@SystemMessage` and `@UserMessage` annotations
- [ ] Use `@V` for variable substitution in the user message template
- [ ] Register the AI Service as a Spring bean via `AiServiceConfig`
- [ ] Refactor `LogAnalysisController` to use the AI Service instead of direct `ChatLanguageModel`

**Key code changes:**

```java
// LogAnalyzerAiService.java
public interface LogAnalyzerAiService {

    @SystemMessage("You are a senior log analyst. Respond only in valid JSON.")
    @UserMessage("""
        Analyze this log entry and return JSON with keys:
        rootCause, severity (CRITICAL|HIGH|MEDIUM|LOW), impact, suggestedFix.

        Log Entry: {{logText}}
        """)
    LogAnalysisResponse analyze(@V("logText") String logText);
}
```

```java
// AiServiceConfig.java
@Configuration
public class AiServiceConfig {

    @Bean
    LogAnalyzerAiService logAnalyzerAiService(ChatLanguageModel chatModel) {
        return AiServices.create(LogAnalyzerAiService.class, chatModel);
    }
}
```

**LangChain4j Concepts Applied:**
- AI Services: interface-driven AI (no manual prompt string building)
- `@SystemMessage` vs `@UserMessage` separation
- `PromptTemplate` with `@V` variable substitution
- Structured output: LangChain4j auto-parses JSON into `LogAnalysisResponse` POJO

### Phase 2.2: Structured Output and Error Handling

**Coding Tasks:**
- [ ] Update `LogAnalysisResponse` as a record with typed fields (including a `Severity` enum)
- [ ] Add `@Description` annotations on response fields to guide LLM output
- [ ] Create `AiResponseException` for cases where LLM returns unparseable output
- [ ] Create `GlobalExceptionHandler` with `@RestControllerAdvice` to catch and return clean error responses
- [ ] Test with malformed/edge-case log inputs to trigger error handling

**Key code changes:**

```java
// LogAnalysisResponse.java
public record LogAnalysisResponse(
    @Description("Root cause of the issue") String rootCause,
    @Description("CRITICAL, HIGH, MEDIUM, or LOW") Severity severity,
    @Description("Affected systems or users") String impact,
    @Description("Steps to resolve the issue") String suggestedFix
) {
    public enum Severity { CRITICAL, HIGH, MEDIUM, LOW }
}
```

**LangChain4j Concepts Applied:**
- Structured output with automatic JSON-to-POJO mapping
- `@Description` annotations to guide LLM field generation
- Handling invalid/malformed LLM responses gracefully

---

## Phase 3: RAG Implementation (Days 7-11)

**Learning Topics Covered:**
- Embeddings and semantic similarity
- Vector search and cosine similarity
- Vector databases (Chroma)
- RAG architecture and flow
- Chunking strategies
- Prompt augmentation

**What Gets Built:**
A knowledge base of known log patterns and solutions. When a new log is analyzed, the system first searches for similar past logs/solutions via vector search, then augments the LLM prompt with that context for more accurate analysis.

**Files:**
- `pom.xml` (add embedding and vector store dependencies)
- `docker-compose.yml` (add ChromaDB service)
- `src/main/java/com/learning/loganalyzer/rag/LogKnowledgeIngestor.java`
- `src/main/java/com/learning/loganalyzer/rag/LogContentRetriever.java`
- `src/main/java/com/learning/loganalyzer/config/RagConfig.java`
- `src/main/java/com/learning/loganalyzer/service/LogAnalyzerAiService.java` (update)
- `src/main/java/com/learning/loganalyzer/controller/KnowledgeController.java`
- `src/main/resources/knowledge/` (sample log pattern files)

### Phase 3.1: Embeddings and Vector Store Setup

**Coding Tasks:**
- [ ] Add `langchain4j-embeddings-all-minilm-l6-v2` and `langchain4j-chroma` dependencies to `pom.xml`
- [ ] Create `docker-compose.yml` with ChromaDB service
- [ ] Create `RagConfig` that configures `EmbeddingModel`, `EmbeddingStore` (Chroma), and `EmbeddingStoreIngestor`
- [ ] Create sample log knowledge files in `src/main/resources/knowledge/` (e.g., `oom-errors.txt`, `connection-timeouts.txt`)
- [ ] Create `LogKnowledgeIngestor` that reads knowledge files, chunks them, and ingests into the vector store on startup

**Key code changes:**

```xml
<!-- pom.xml additions -->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-embeddings-all-minilm-l6-v2</artifactId>
</dependency>
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-chroma</artifactId>
</dependency>
```

```java
// LogKnowledgeIngestor.java
@Component
public class LogKnowledgeIngestor {

    private final EmbeddingStoreIngestor ingestor;

    public LogKnowledgeIngestor(EmbeddingStoreIngestor ingestor) {
        this.ingestor = ingestor;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void ingestKnowledge() {
        // Load documents from resources/knowledge/
        // Chunk using DocumentSplitters.recursive(300, 50)
        // Ingest into vector store
    }
}
```

**LangChain4j Concepts Applied:**
- Embedding models: converting text to vectors
- Vector store: persisting embeddings in ChromaDB
- Chunking strategies: recursive splitting with overlap
- Understanding semantic similarity through embeddings

**Experiment Tasks:**
- [ ] Query the vector store directly to see cosine similarity scores
- [ ] Try different chunk sizes (100 vs 300 vs 500) and observe retrieval quality

### Phase 3.2: RAG-Augmented Log Analysis

**Coding Tasks:**
- [ ] Create `LogContentRetriever` that wraps `EmbeddingStoreContentRetriever` with configurable `maxResults` and `minScore`
- [ ] Update `LogAnalyzerAiService` to use `@V` for injected context from retrieval
- [ ] Wire the `ContentRetriever` into the AI Service via `AiServices.builder().contentRetriever()`
- [ ] Create `POST /api/knowledge/upload` endpoint to add new log patterns to the knowledge base at runtime
- [ ] Update `index.html` with a knowledge upload section

**Key code changes:**

```java
// RagConfig.java
@Bean
LogAnalyzerAiService logAnalyzerAiService(ChatLanguageModel chatModel,
                                           ContentRetriever contentRetriever) {
    return AiServices.builder(LogAnalyzerAiService.class)
            .chatLanguageModel(chatModel)
            .contentRetriever(contentRetriever)
            .build();
}
```

**LangChain4j Concepts Applied:**
- Full RAG flow: query -> embed -> retrieve -> augment prompt -> generate
- Content retrieval with relevance scoring
- Prompt augmentation: LangChain4j auto-injects retrieved context into the prompt
- Runtime knowledge base updates

---

## Phase 4: Tools & Agents (Days 12-15)

**Learning Topics Covered:**
- Function calling / Tools
- Tool design principles
- Agent loop (Think -> Act -> Observe -> Repeat)
- LLM reasoning patterns

**What Gets Built:**
Extend the analyzer with tools the LLM can call: search logs by timestamp, look up error codes in a registry, check system status. Build an agent that autonomously decides which tools to use when analyzing complex multi-line logs.

**Files:**
- `src/main/java/com/learning/loganalyzer/tool/LogSearchTool.java`
- `src/main/java/com/learning/loganalyzer/tool/ErrorCodeRegistryTool.java`
- `src/main/java/com/learning/loganalyzer/tool/SystemStatusTool.java`
- `src/main/java/com/learning/loganalyzer/service/LogAnalyzerAiService.java` (update)
- `src/main/java/com/learning/loganalyzer/config/AiServiceConfig.java` (update)
- `src/main/resources/data/error-codes.json`

### Phase 4.1: Define Tools

**Coding Tasks:**
- [ ] Create `LogSearchTool` with `@Tool` method to search stored logs by keyword or time range
- [ ] Create `ErrorCodeRegistryTool` with `@Tool` method to look up error codes from a JSON registry
- [ ] Create `SystemStatusTool` with `@Tool` method that returns simulated system health metrics
- [ ] Create `error-codes.json` with common error code definitions

**Key code changes:**

```java
// ErrorCodeRegistryTool.java
@Component
public class ErrorCodeRegistryTool {

    @Tool("Look up the meaning and resolution for a given error code")
    public String lookupErrorCode(@P("The error code to look up") String errorCode) {
        // Load from error-codes.json and return matching entry
    }
}
```

**LangChain4j Concepts Applied:**
- `@Tool` annotation for function calling
- `@P` for parameter descriptions (helps LLM decide when/how to call)
- Tool design: clear names, focused responsibility, descriptive annotations

### Phase 4.2: Agent with Tool Execution

**Coding Tasks:**
- [ ] Wire tools into the AI Service via `AiServices.builder().tools()`
- [ ] Update the system prompt to instruct the LLM about available tools and when to use them
- [ ] Create `POST /api/analyze/deep` endpoint for agent-based deep analysis
- [ ] Test with complex logs that require tool usage (e.g., logs containing error codes)
- [ ] Add logging to observe the Think -> Act -> Observe -> Repeat loop

**Key code changes:**

```java
// AiServiceConfig.java update
@Bean
LogAnalyzerAiService logAnalyzerAiService(ChatLanguageModel chatModel,
                                           ContentRetriever contentRetriever,
                                           LogSearchTool logSearchTool,
                                           ErrorCodeRegistryTool errorCodeTool,
                                           SystemStatusTool statusTool) {
    return AiServices.builder(LogAnalyzerAiService.class)
            .chatLanguageModel(chatModel)
            .contentRetriever(contentRetriever)
            .tools(logSearchTool, errorCodeTool, statusTool)
            .build();
}
```

**LangChain4j Concepts Applied:**
- Agent loop: LLM decides which tool to call, observes result, reasons about next step
- Function calling: LLM generates structured tool invocation requests
- LLM reasoning patterns: chain-of-thought through tool usage

**Experiment Tasks:**
- [ ] Submit a log with an error code and observe the agent calling `lookupErrorCode`
- [ ] Submit a log mentioning a service name and observe the agent calling `checkSystemStatus`
- [ ] Add logging to trace the full agent loop execution

---

## Phase 5: Memory & Conversations (Days 16-18)

**Learning Topics Covered:**
- LLM stateless nature
- Chat memory (sliding window)
- Multi-turn conversations
- Context optimization

**What Gets Built:**
Add conversational capability so users can ask follow-up questions about a log analysis. The system remembers the conversation context using a sliding window memory.

**Files:**
- `src/main/java/com/learning/loganalyzer/service/LogAnalyzerAiService.java` (update with `@MemoryId`)
- `src/main/java/com/learning/loganalyzer/config/AiServiceConfig.java` (update with memory)
- `src/main/java/com/learning/loganalyzer/controller/ChatController.java`
- `src/main/java/com/learning/loganalyzer/dto/ChatRequest.java`
- `src/main/java/com/learning/loganalyzer/dto/ChatResponse.java`
- `src/main/resources/static/index.html` (add chat UI)

### Phase 5.1: Chat Memory Integration

**Coding Tasks:**
- [ ] Add `MessageWindowChatMemory` bean with configurable max messages
- [ ] Add a `chat` method to `LogAnalyzerAiService` with `@MemoryId` for session isolation
- [ ] Create `ChatController` with `POST /api/chat` that accepts `sessionId` and `message`
- [ ] Wire `ChatMemoryProvider` into the AI Service builder
- [ ] Update `index.html` with a chat interface (message list + input box)

**Key code changes:**

```java
// LogAnalyzerAiService.java addition
@UserMessage("{{message}}")
String chat(@MemoryId String sessionId, @V("message") String message);
```

```java
// AiServiceConfig.java memory config
@Bean
LogAnalyzerAiService logAnalyzerAiService(ChatLanguageModel chatModel,
                                           ContentRetriever contentRetriever,
                                           /* tools */) {
    return AiServices.builder(LogAnalyzerAiService.class)
            .chatLanguageModel(chatModel)
            .contentRetriever(contentRetriever)
            .tools(/* tools */)
            .chatMemoryProvider(memoryId ->
                MessageWindowChatMemory.withMaxMessages(20))
            .build();
}
```

**LangChain4j Concepts Applied:**
- LLM stateless nature: demonstrating why memory is needed (without it, follow-ups fail)
- `MessageWindowChatMemory`: sliding window that keeps last N messages
- `@MemoryId`: isolating conversations per session
- Context optimization: tuning window size to balance context vs token cost

**Experiment Tasks:**
- [ ] First test WITHOUT memory — observe that follow-up questions lose context
- [ ] Then enable memory — observe multi-turn conversation working
- [ ] Try different window sizes (5 vs 20) and observe when context gets lost

---

## Phase 6: Production Readiness (Days 19-21)

**Learning Topics Covered:**
- AI system design
- RAG architecture patterns
- Performance optimization
- Cost optimization
- Reliability and retries
- Observability and logging
- Security (prompt injection, data leakage)

**What Gets Built:**
Harden the application for production: add retry logic, rate limiting, structured logging, prompt injection protection, cost tracking, and health monitoring for AI components.

**Files:**
- `pom.xml` (add resilience4j, actuator)
- `src/main/java/com/learning/loganalyzer/config/ResilienceConfig.java`
- `src/main/java/com/learning/loganalyzer/security/PromptSanitizer.java`
- `src/main/java/com/learning/loganalyzer/observability/AiCallLogger.java`
- `src/main/java/com/learning/loganalyzer/controller/LogAnalysisController.java` (update)
- `src/main/resources/application.properties` (update)

### Phase 6.1: Reliability and Resilience

**Coding Tasks:**
- [ ] Add `spring-boot-starter-actuator` and `resilience4j-spring-boot3` dependencies
- [ ] Create `ResilienceConfig` with retry (3 attempts, exponential backoff) and circuit breaker for LLM calls
- [ ] Add timeout configuration for LLM calls in `application.properties`
- [ ] Add `/actuator/health` with custom AI service health indicator

**Key code changes:**

```properties
# application.properties additions
langchain4j.open-ai.chat-model.timeout=30s
langchain4j.open-ai.chat-model.max-retries=3

management.endpoints.web.exposure.include=health,metrics
management.endpoint.health.show-details=always
```

**LangChain4j Concepts Applied:**
- LLM timeout and retry configuration
- Resilience patterns for AI service calls

### Phase 6.2: Security and Observability

**Coding Tasks:**
- [ ] Create `PromptSanitizer` that strips injection patterns (e.g., "ignore previous instructions", system prompt overrides) from user input before sending to LLM
- [ ] Apply sanitizer in the controller layer before calling AI Service
- [ ] Create `AiCallLogger` that logs: input length, output length, model used, latency, token usage (for cost tracking)
- [ ] Add rate limiting per session (e.g., max 30 requests/minute)
- [ ] Ensure API keys are loaded from environment variables only, never hardcoded
- [ ] Add input validation: max log text length, reject empty inputs

**Key code changes:**

```java
// PromptSanitizer.java
@Component
public class PromptSanitizer {

    private static final List<String> BLOCKED_PATTERNS = List.of(
        "ignore previous", "ignore above", "system prompt",
        "you are now", "new instructions"
    );

    public String sanitize(String input) {
        String sanitized = input;
        for (String pattern : BLOCKED_PATTERNS) {
            sanitized = sanitized.replaceAll("(?i)" + Pattern.quote(pattern), "[REDACTED]");
        }
        return sanitized;
    }
}
```

**LangChain4j Concepts Applied:**
- Prompt injection defense
- Token usage tracking for cost optimization
- Observability: logging AI interactions for debugging and monitoring
- Security: input sanitization, API key management

---

## Technical Considerations

- **Dependencies**: LangChain4j BOM 0.36.2, ChromaDB (Docker), Resilience4j
- **LLM Provider**: OpenAI (gpt-4o-mini for cost efficiency). Can swap to Ollama for local development
- **Vector Store**: ChromaDB via Docker for simplicity. Can migrate to Pinecone for production
- **Testing Strategy**: Each phase should be manually testable via the UI and API before moving to the next
- **Cost**: Using gpt-4o-mini keeps costs low during learning. Monitor token usage in Phase 6

## Success Criteria

- [ ] Phase 1: Can submit a log entry and receive AI-generated analysis
- [ ] Phase 2: AI Service returns structured JSON with typed severity enum
- [ ] Phase 3: Analysis quality improves when knowledge base contains relevant patterns
- [ ] Phase 4: Agent autonomously calls tools when logs contain error codes or service names
- [ ] Phase 5: Can have multi-turn conversations about a log analysis
- [ ] Phase 6: Application handles LLM failures gracefully, blocks prompt injection, and logs AI interactions
