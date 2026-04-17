# Changelog - Phase 1: Basic Log Analysis

**Date:** 2026-04-16
**Stories Covered:** 1.1 (Submit Log Text), 1.2 (Upload Log File), 1.3 (Preprocess Logs)

---

## Dependencies Added

- `langchain4j-bom` 0.36.2 (dependency management)
- `langchain4j-open-ai-spring-boot-starter` (OpenAI integration with Spring Boot auto-configuration)

## Configuration Changes

**File:** `src/main/resources/application.properties`

- `langchain4j.open-ai.chat-model.api-key` — reads from `$OPENAI_API_KEY` environment variable
- `langchain4j.open-ai.chat-model.model-name` — set to `gpt-4o-mini`
- `langchain4j.open-ai.chat-model.temperature` — set to `0.3` (low for deterministic log analysis)
- `log-analyzer.max-log-length` — set to `12000` characters

## New Files

| File | Purpose |
|------|---------|
| `src/main/java/com/learning/loganalyzer/service/LogPreprocessor.java` | Cleans log text — strips whitespace, collapses consecutive blank lines, truncates to max length |
| `src/main/java/com/learning/loganalyzer/dto/LogAnalysisRequest.java` | Request DTO — Java record with `logText` field |
| `src/main/java/com/learning/loganalyzer/controller/LogAnalysisController.java` | REST controller with two endpoints for log analysis |

## Modified Files

| File | Change |
|------|--------|
| `pom.xml` | Added LangChain4j BOM and OpenAI starter dependency |
| `src/main/resources/application.properties` | Added LLM and preprocessing config |
| `src/main/resources/static/index.html` | Added textarea, file upload, analyze buttons, result/error display with JS |
| `src/main/resources/static/css/style.css` | Added styles for form elements, result block, error section, loading state |

## API Endpoints Added

| Method | Endpoint | Input | Output |
|--------|----------|-------|--------|
| POST | `/api/analyze` | JSON body: `{ "logText": "..." }` | Plain text AI analysis |
| POST | `/api/analyze/file` | Multipart file upload (`.log`, `.txt`) | Plain text AI analysis |

## How to Run

```bash
export OPENAI_API_KEY=your-key-here
mvn spring-boot:run
```

Open `http://localhost:8080` to use the UI.
