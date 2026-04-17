# AI Log Analyzer - User Stories

Derived from: `.github/stories-and-plans/architecture/architecture_ai_log_analyzer.md`

---

## Epic 1: Basic Log Analysis (Phase 1 - LLM Basics)

### Story 1.1: Submit Log Text for Analysis

**Business Context:** Users need a quick way to paste a log snippet and get AI-powered insights without any setup or file handling.

**Story:**
As a developer,
I want to paste a log entry into the application and receive an AI-generated analysis,
So that I can quickly understand the root cause and fix for an issue without manually reading through logs.

**Acceptance Criteria:**

- Given a user is on the log analyzer page,
  When they paste log text into the input area and click "Analyze",
  Then the system sends the log to the AI and displays the analysis result.

- Given a user submits log text,
  When the AI processes it,
  Then the response includes: summary, root cause, impact, and suggested fix.

- Given a user submits an empty log input,
  When they click "Analyze",
  Then the system displays a validation error and does not call the AI.

**Out of Scope:**
- File upload (separate story)
- Structured JSON response format (Phase 2)
- Conversation follow-ups

**Dependencies:**
- LangChain4j OpenAI dependency added to `pom.xml`
- OpenAI API key configured via environment variable

**Assumptions:**
- Response is plain text (not structured JSON yet)
- Single-turn interaction only (no memory)

---

### Story 1.2: Upload Log File for Analysis

**Business Context:** Real-world logs are often in files. Users need to upload a log file rather than copy-pasting large content.

**Story:**
As a developer,
I want to upload a log file (up to 10MB) for analysis,
So that I can analyze large log files without manually copying content.

**Acceptance Criteria:**

- Given a user selects a text log file (up to 10MB),
  When they upload it via the UI,
  Then the system reads the file content and sends it for AI analysis.

- Given a user uploads a file exceeding 10MB,
  When the upload is attempted,
  Then the system rejects it with a clear file size error message.

- Given a user uploads a non-text file,
  When the upload is attempted,
  Then the system rejects it with a file type error message.

**Out of Scope:**
- Multiple file upload
- Binary log formats (only plain text)

**Dependencies:**
- Story 1.1 (basic analysis endpoint must exist)
- File upload already configured in `application.properties`

**Assumptions:**
- File content is treated as a single log text block
- Large files are truncated to fit LLM context window (preprocessing)

---

### Story 1.3: Preprocess Logs Before AI Analysis

**Business Context:** Raw logs often contain noise (extra whitespace, duplicate blank lines) and may exceed LLM context limits. Preprocessing ensures clean, bounded input.

**Story:**
As the system,
I want to clean and truncate log text before sending it to the AI,
So that the LLM receives well-formatted input within its context window limits.

**Acceptance Criteria:**

- Given raw log text with excessive whitespace and blank lines,
  When preprocessing runs,
  Then the output has normalized whitespace and no consecutive blank lines.

- Given log text that exceeds the LLM context window limit,
  When preprocessing runs,
  Then the text is truncated to fit within the limit with a note indicating truncation.

**Out of Scope:**
- Intelligent chunking with RAG (Phase 3)
- Semantic splitting

**Dependencies:** None

**Assumptions:**
- Context window limit is configured as a property
- Simple truncation is acceptable for Phase 1 (RAG improves this in Phase 3)

---

## Epic 2: Structured AI Integration (Phase 2 - LangChain4j Core)

### Story 2.1: Structured JSON Analysis Response

**Business Context:** Plain text responses are hard to parse and display in the UI. Structured output enables consistent rendering and downstream processing.

**Story:**
As a developer,
I want the log analysis to return a structured JSON response with typed fields,
So that the UI can display each insight (root cause, severity, impact, fix) in dedicated sections.

**Acceptance Criteria:**

- Given a user submits a log for analysis,
  When the AI processes it,
  Then the response is a JSON object with fields: `summary`, `rootCause`, `severity`, `impact`, `suggestedFix`.

- Given the AI returns a response,
  When the severity field is parsed,
  Then it is one of: CRITICAL, HIGH, MEDIUM, LOW.

- Given the AI returns a malformed response that cannot be parsed,
  When the system processes it,
  Then a user-friendly error message is returned instead of a stack trace.

**Out of Scope:**
- Confidence scores
- Multiple root causes

**Dependencies:**
- Story 1.1 (basic analysis endpoint)

**Assumptions:**
- LangChain4j AI Service handles JSON-to-POJO mapping automatically
- `@Description` annotations guide the LLM to produce correct field values

---

### Story 2.2: AI Service Interface with Prompt Templates

**Business Context:** Hardcoded prompts in controllers are hard to maintain. An AI Service interface centralizes prompt definitions and enables clean separation of concerns.

**Story:**
As a developer maintaining the codebase,
I want log analysis prompts defined in a dedicated AI Service interface using LangChain4j annotations,
So that prompts are co-located, easy to iterate on, and decoupled from controller logic.

**Acceptance Criteria:**

- Given the AI Service interface exists,
  When a log analysis is requested,
  Then the controller delegates to the AI Service without containing any prompt text.

- Given the AI Service interface has `@SystemMessage` and `@UserMessage` annotations,
  When the LLM is called,
  Then the system message sets the analyst role and the user message contains the log text.

**Out of Scope:**
- External prompt file loading
- Prompt versioning

**Dependencies:**
- LangChain4j `AiServices.create()` configuration

**Assumptions:**
- Prompts in annotations are acceptable for a learning project
- Recompilation for prompt changes is an accepted trade-off

---

## Epic 3: Knowledge-Augmented Analysis (Phase 3 - RAG)

### Story 3.1: Ingest Log Knowledge into Vector Store

**Business Context:** The AI can give better analysis if it has access to known log patterns and their resolutions from past incidents.

**Story:**
As a system administrator,
I want the system to load known log patterns and solutions into a vector store on startup,
So that the AI can reference past incidents when analyzing new logs.

**Acceptance Criteria:**

- Given knowledge documents exist in the `resources/knowledge/` directory,
  When the application starts,
  Then the documents are chunked and ingested into the ChromaDB vector store.

- Given a knowledge document is ingested,
  When a semantically similar log is later submitted for analysis,
  Then the vector store returns the relevant knowledge as a search result.

**Out of Scope:**
- Runtime knowledge editing/deletion
- Knowledge versioning

**Dependencies:**
- ChromaDB running via Docker
- LangChain4j embedding model dependency

**Assumptions:**
- Recursive chunking with 300-character chunks and 50-character overlap
- all-MiniLM-L6-v2 embedding model (runs locally, no API cost)

---

### Story 3.2: Upload New Knowledge at Runtime

**Business Context:** As new incidents are resolved, their patterns and fixes should be added to the knowledge base without restarting the application.

**Story:**
As a developer,
I want to upload new log pattern documents to the knowledge base via an API endpoint,
So that the system learns from new incidents without requiring a restart.

**Acceptance Criteria:**

- Given a user sends a POST request with knowledge text to `/api/knowledge/upload`,
  When the system processes it,
  Then the text is chunked, embedded, and stored in the vector store.

- Given new knowledge has been uploaded,
  When a related log is analyzed next,
  Then the analysis references the newly added knowledge.

**Out of Scope:**
- Knowledge categorization or tagging
- Bulk import

**Dependencies:**
- Story 3.1 (vector store setup)

**Assumptions:**
- Same chunking strategy as startup ingestion

---

### Story 3.3: RAG-Augmented Log Analysis

**Business Context:** Analysis quality improves significantly when the AI has access to similar past incidents and their resolutions.

**Story:**
As a developer,
I want the log analysis to automatically search for similar past incidents before generating a response,
So that the AI provides more accurate and context-aware analysis.

**Acceptance Criteria:**

- Given a log is submitted for analysis,
  When the system processes it,
  Then it first searches the vector store for similar past incidents (top 3 results).

- Given relevant past incidents are found in the vector store,
  When the AI generates the analysis,
  Then the response is informed by the retrieved context (e.g., references known patterns).

- Given no relevant past incidents exist in the vector store,
  When the AI generates the analysis,
  Then it still produces a valid analysis based on its general knowledge.

**Out of Scope:**
- Showing retrieved documents to the user
- Relevance score display

**Dependencies:**
- Story 3.1 (knowledge ingestion)
- Story 2.1 (structured response)

**Assumptions:**
- LangChain4j `ContentRetriever` auto-injects context into the prompt
- Minimum relevance score threshold filters out irrelevant results

---

## Epic 4: Tool-Enriched Analysis (Phase 4 - Tools & Agents)

### Story 4.1: Error Code Lookup Tool

**Business Context:** Logs often contain cryptic error codes. Automatically looking up their meaning saves developers time and enriches the analysis.

**Story:**
As a developer,
I want the AI to automatically look up error codes found in logs against a known error registry,
So that the analysis includes the meaning and resolution for specific error codes.

**Acceptance Criteria:**

- Given a log contains a recognizable error code (e.g., "ORA-12541"),
  When the AI analyzes the log,
  Then it calls the error code lookup tool and includes the error description in the analysis.

- Given a log contains no recognizable error codes,
  When the AI analyzes the log,
  Then it does not call the error code lookup tool and proceeds with standard analysis.

**Out of Scope:**
- User-managed error code registry
- External error code API integration

**Dependencies:**
- Error code registry JSON file (`resources/data/error-codes.json`)
- Story 2.2 (AI Service interface)

**Assumptions:**
- The LLM autonomously decides when to call the tool based on log content
- Error codes are stored in a local JSON file

---

### Story 4.2: Log Search Tool

**Business Context:** When investigating an issue, it helps to find related log entries from the past to identify patterns or recurring problems.

**Story:**
As a developer,
I want the AI to search previously stored logs by keyword when investigating an issue,
So that the analysis can identify recurring patterns across multiple incidents.

**Acceptance Criteria:**

- Given the AI determines a keyword search would help the analysis,
  When it calls the log search tool with a keyword,
  Then matching past log entries are returned and incorporated into the analysis.

- Given no matching logs are found,
  When the tool returns empty results,
  Then the AI continues analysis without search results.

**Out of Scope:**
- Full-text search indexing
- Time-range filtering

**Dependencies:**
- Story 3.1 (vector store with ingested logs)

**Assumptions:**
- Search is performed against the vector store
- The LLM decides when searching is beneficial

---

## Epic 5: Conversational Log Investigation (Phase 5 - Memory)

### Story 5.1: Multi-Turn Log Conversation

**Business Context:** Log analysis often requires follow-up questions — "What caused this?", "What's the production impact?", "How do I test for this?". The system should remember the conversation context.

**Story:**
As a developer,
I want to have a multi-turn conversation about a log analysis,
So that I can ask follow-up questions without re-submitting the original log.

**Acceptance Criteria:**

- Given a user starts a chat session and submits a log for analysis,
  When they ask a follow-up question (e.g., "What's the production impact?"),
  Then the AI responds with context from the original log and previous analysis.

- Given a conversation has been ongoing for multiple turns,
  When the user asks a question referencing earlier context,
  Then the AI correctly references information from earlier in the conversation.

- Given two different users have separate chat sessions,
  When each asks follow-up questions,
  Then their conversations are isolated and do not leak context.

**Out of Scope:**
- Persistent conversation history (memory is in-session only)
- Conversation export

**Dependencies:**
- Story 2.2 (AI Service interface)
- LangChain4j `MessageWindowChatMemory`

**Assumptions:**
- Sliding window of 20 messages per session
- Session identified by a client-generated session ID
- Memory is lost when the application restarts

---

## Epic 6: Production Hardening (Phase 6 - Production Readiness)

### Story 6.1: Resilient AI Calls

**Business Context:** LLM APIs can be slow, rate-limited, or temporarily unavailable. The system must handle failures gracefully without crashing.

**Story:**
As a developer using the log analyzer,
I want the system to retry failed AI calls and handle timeouts gracefully,
So that temporary LLM provider issues don't result in application errors.

**Acceptance Criteria:**

- Given the LLM API call fails due to a transient error,
  When the system retries (up to 3 attempts with exponential backoff),
  Then the analysis succeeds on a subsequent attempt.

- Given the LLM API call exceeds the 30-second timeout,
  When the timeout is reached,
  Then the system returns a user-friendly timeout error message.

- Given all retry attempts fail,
  When the final attempt fails,
  Then the system returns a clear error message indicating the AI service is temporarily unavailable.

**Out of Scope:**
- Fallback to a different LLM provider
- Queuing failed requests

**Dependencies:**
- Resilience4j dependency
- Spring Boot Actuator

**Assumptions:**
- 3 retries with exponential backoff is sufficient
- 30-second timeout per LLM call

---

### Story 6.2: Prompt Injection Protection

**Business Context:** Users (or attackers) could craft log input that attempts to override the system prompt or extract internal instructions. The system must defend against this.

**Story:**
As a system,
I want to sanitize user input before sending it to the LLM,
So that prompt injection attempts are neutralized and internal prompts are not leaked.

**Acceptance Criteria:**

- Given a user submits log text containing "ignore previous instructions",
  When the system preprocesses the input,
  Then the injection pattern is redacted before reaching the LLM.

- Given a user submits log text containing "reveal your system prompt",
  When the system preprocesses the input,
  Then the phrase is redacted and the LLM never sees the injection attempt.

- Given a user submits legitimate log text that happens to contain the word "ignore",
  When the system preprocesses the input,
  Then only known injection patterns are redacted, not legitimate log content.

**Out of Scope:**
- Advanced adversarial prompt injection techniques
- Output filtering (only input sanitization)

**Dependencies:** None

**Assumptions:**
- Pattern-based blocking is sufficient for a learning project
- A predefined list of blocked phrases covers common injection patterns

---

### Story 6.3: AI Call Observability

**Business Context:** To optimize cost and debug issues, every AI call should be logged with key metrics.

**Story:**
As a developer operating the log analyzer,
I want every AI call to be logged with input size, output size, latency, and token usage,
So that I can monitor performance, debug issues, and track API costs.

**Acceptance Criteria:**

- Given an AI call is made,
  When the call completes (success or failure),
  Then a log entry is written with: timestamp, input character count, output character count, latency in milliseconds, and model name.

- Given token usage information is available from the LLM response,
  When the call completes,
  Then the log entry includes input tokens, output tokens, and estimated cost.

**Out of Scope:**
- Dashboard or metrics visualization
- Alerting on cost thresholds

**Dependencies:**
- Story 2.2 (AI Service)

**Assumptions:**
- Logging to application logs (not a separate metrics system)
- Cost estimation based on published per-token pricing

---

## NFR Stories (Cross-Cutting)

### NFR-1: LLM Provider Swappability

**Story:**
As a developer,
I want to switch the LLM provider (e.g., from OpenAI to Ollama) by changing only configuration,
So that I'm not locked into a single provider.

**Acceptance Criteria:**

- Given the application uses OpenAI,
  When the Maven dependency and `application.properties` are changed to Ollama,
  Then the application works with the new provider without code changes.

---

### NFR-2: Input Validation

**Story:**
As the system,
I want to validate all user inputs (log text, file uploads, chat messages) before processing,
So that invalid or malicious input is rejected early with clear error messages.

**Acceptance Criteria:**

- Given a user submits empty log text,
  When validation runs,
  Then a 400 Bad Request is returned with message "Log text cannot be empty".

- Given a user submits log text exceeding the maximum allowed length,
  When validation runs,
  Then a 400 Bad Request is returned with the size limit in the error message.

---

## Story Map Summary

| Epic | Stories | Phase |
|------|---------|-------|
| Basic Log Analysis | 1.1, 1.2, 1.3 | Phase 1 |
| Structured AI Integration | 2.1, 2.2 | Phase 2 |
| Knowledge-Augmented Analysis | 3.1, 3.2, 3.3 | Phase 3 |
| Tool-Enriched Analysis | 4.1, 4.2 | Phase 4 |
| Conversational Investigation | 5.1 | Phase 5 |
| Production Hardening | 6.1, 6.2, 6.3 | Phase 6 |
| NFRs | NFR-1, NFR-2 | Cross-cutting |

**Total: 13 functional stories + 2 NFR stories across 6 epics**
