# Log Analyzer

AI-powered log analysis application built with Spring Boot and LangChain4j.

## Project Structure

```
log-analyzer/
├── src/
│   ├── main/
│   │   ├── java/com/learning/loganalyzer/
│   │   │   ├── LogAnalyzerApplication.java
│   │   │   └── controller/
│   │   │       └── HealthController.java
│   │   └── resources/
│   │       ├── application.properties
│   │       └── static/
│   │           ├── index.html
│   │           └── css/
│   │               └── style.css
│   └── test/
│       └── java/com/learning/loganalyzer/
│           └── LogAnalyzerApplicationTests.java
└── pom.xml
```

## Prerequisites

- Java 17 or higher
- Maven 3.6+

## Running the Application

```bash
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

## Testing

```bash
mvn test
```

## API Endpoints

- `GET /api/health` - Health check endpoint

## Development Phases

This project will be built incrementally following the learning roadmap:

- **Phase 1 (Days 1-3):** LLM Fundamentals & Basic AI Integration
- **Phase 2 (Days 4-6):** LangChain4j Core & Clean Architecture
- **Phase 3 (Days 7-11):** RAG Implementation
- **Phase 4 (Days 12-15):** Tools & Agents
- **Phase 5 (Days 16-18):** Memory & Conversations
- **Phase 6 (Days 19-21):** Production Readiness

## Current Status

✅ Basic project structure created
⏳ LangChain4j integration pending
⏳ AI features pending

## License

MIT
