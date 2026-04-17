# Copilot Instructions - Splitwise-Lite

This repository contains the Splitwise-Lite expense-sharing application. This file provides quick navigation to all AI agent guidance documents.

## Documentation Structure

### **Start Here: Project Context**

#### [**Technical Context**](../context/technical-context.md)
**Purpose**: Complete system architecture, data flows, and technical decisions  
**What it covers**:
- System overview and architecture (Java/Spring Boot backend + React frontend)
- MongoDB data model and persistence strategy
- API endpoint documentation
- Docker Compose deployment
- Intentional legacy patterns (for learning)
- Development workflow and debugging

**When to use**: 
- First time working in this codebase
- Understanding how backend and frontend interact
- Debugging issues
- Making architectural decisions
- Understanding the workshop learning objectives

#### [**Business Domain Context**](../context/business-domain-context.md)
**Purpose**: Domain concepts, business logic, and expense-sharing workflows  
**What it covers**:
- Core domain concepts (Groups, Members, Expenses, Splits)
- Expense calculation algorithms
- Balance and settlement logic
- Business rules and constraints

**When to use**:
- Understanding domain concepts
- Implementing new features
- Validating business logic
- Understanding settlement algorithm

---

### **Coding Standards & Guidelines**

#### [**Core Standards**](./guidelines/core-standards.md) ⭐ READ FIRST
**Purpose**: Universal coding principles applicable to ALL languages and projects  
**What it covers**:
- General principles (KISS, YAGNI, DRY, Boy Scout Rule, SOLID)
- Code smell detection and elimination
- Method/class size guidelines
- Naming conventions and readability requirements
- Cross-functional requirements (error handling, logging, security, performance, i18n)
- Testing best practices

**When to consider**: 
- **Before writing ANY code** - these are mandatory principles
- When reviewing code quality
- Resolving design decisions
- Identifying code smells
- Refactoring legacy code

#### [**Java & Spring Boot Standards**](./guidelines/java-spring-boot.md)
**Purpose**: Java 17 and Spring Boot 3.2 best practices for the **backend service**  
**What it covers**:
- Java language standards (modern Java features, type system, null safety)
- Spring Boot patterns (dependency injection, component annotations)
- Layered architecture (Controller → Service → Repository)
- MongoDB with Spring Data
- DTOs and validation (Bean Validation)
- Exception handling and global error handling
- Transaction management
- Testing (JUnit 5, Mockito, Testcontainers)
- Logging and configuration

**When to use**:
- Working on the `backend/` service
- Writing Spring Boot controllers, services, or repositories
- Working with MongoDB entities
- Implementing REST API endpoints
- Writing backend tests

#### [**React & JavaScript Standards**](./guidelines/react-javascript.md)
**Purpose**: React 18.2 and modern JavaScript best practices for the **frontend service**  
**What it covers**:
- Modern JavaScript (ES6+): const/let, arrow functions, destructuring, async/await
- React functional components and hooks
- State management (useState, useEffect, Context API)
- Component design patterns (presentational vs container)
- API integration with Axios
- React Router v6 for routing
- Forms and validation
- Error handling (Error Boundaries)
- Testing (React Testing Library, Jest)
- Performance and accessibility

**When to use**:
- Working on the `frontend/` service
- Writing React components
- Managing state and side effects
- Integrating with backend APIs
- Writing frontend tests

---

## Repository Structure

```
splitwise-lite/
├── backend/              # Spring Boot backend (Java 17)
│   ├── src/
│   │   ├── main/java/com/workshop/splitwise/
│   │   │   ├── controller/      # REST API endpoints
│   │   │   ├── service/         # Business logic
│   │   │   ├── repository/      # MongoDB data access
│   │   │   ├── model/           # Domain entities
│   │   │   ├── dto/             # Data transfer objects
│   │   │   ├── util/            # Utility classes
│   │   │   └── config/          # Configuration
│   │   └── test/                # Backend tests
│   └── pom.xml                  # Maven dependencies
├── frontend/             # React frontend (JavaScript)
│   ├── src/
│   │   ├── components/          # React components
│   │   ├── services/            # API client
│   │   ├── App.js               # Root component
│   │   └── index.js             # Entry point
│   └── package.json             # npm dependencies
├── context/              # Documentation
│   ├── technical-context.md
│   └── business-domain-context.md
├── guidelines/           # Coding standards
│   ├── core-standards.md
│   ├── java-spring-boot.md
│   └── react-javascript.md
└── docker-compose.yml    # Container orchestration
```

---

## Recommended Workflow

### For Backend Development (Java/Spring Boot)
1. **First visit**: Read [technical-context.md](../context/technical-context.md)
2. **Before coding**: Review [core-standards.md](./guidelines/core-standards.md)
3. **While coding**: Follow [java-spring-boot.md](./guidelines/java-spring-boot.md)
4. **Always**: Run `mvn test` before committing
5. **Testing**: Write unit tests for services, integration tests for repositories

### For Frontend Development (React/JavaScript)
1. **First visit**: Read [technical-context.md](../context/technical-context.md)
2. **Before coding**: Review [core-standards.md](./guidelines/core-standards.md)
3. **While coding**: Follow [react-javascript.md](./guidelines/react-javascript.md)
4. **Always**: Run `npm test` before committing
5. **Testing**: Write component tests with React Testing Library

### Full Stack Development
1. **Understanding the system**: Read both technical and business context
2. **Backend changes**: Java/Spring Boot guidelines
3. **Frontend changes**: React/JavaScript guidelines
4. **Integration**: Test end-to-end flow using Docker Compose
5. **Running locally**: `docker compose up --build`

---

## Quick Reference by Task

| Task | Guidelines to Follow |
|------|---------------------|
| REST API endpoint | [Core](./guidelines/core-standards.md) → [Java/Spring Boot](./guidelines/java-spring-boot.md) § Controller Layer |
| Service layer logic | [Core](./guidelines/core-standards.md) → [Java/Spring Boot](./guidelines/java-spring-boot.md) § Service Layer |
| MongoDB repository | [Java/Spring Boot](./guidelines/java-spring-boot.md) § Repository Layer |
| Domain entity | [Java/Spring Boot](./guidelines/java-spring-boot.md) § Domain Models |
| React component | [Core](./guidelines/core-standards.md) → [React/JavaScript](./guidelines/react-javascript.md) § Component Design |
| API integration | [React/JavaScript](./guidelines/react-javascript.md) § API Integration |
| Form handling | [React/JavaScript](./guidelines/react-javascript.md) § Forms and Validation |
| State management | [React/JavaScript](./guidelines/react-javascript.md) § State Management |
| Error handling | [Core](./guidelines/core-standards.md) § Error Handling + service-specific guide |
| Testing | [Core](./guidelines/core-standards.md) § Testing + service-specific guide |

---

## Code Review Checklist

Before submitting code for review:

- [ ] **Core Standards**: Applied SOLID principles, no code smells, small methods/classes
- [ ] **Types**: Backend uses proper Java types, Frontend has PropTypes
- [ ] **Error Handling**: Comprehensive error handling with proper logging
- [ ] **Security**: Input validation, no hardcoded secrets, sanitized data
- [ ] **Testing**: Unit tests for services/utilities, component tests for React
- [ ] **Logging**: Structured logging with appropriate levels
- [ ] **Documentation**: Complex logic has explanatory comments (WHY, not WHAT)
- [ ] **Performance**: No N+1 queries, proper indexing, resource cleanup
- [ ] **Backend**: DTOs for API, transaction management, Bean Validation
- [ ] **Frontend**: Functional components with hooks, proper state management

---

## Additional Resources

- [Spring Boot Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [Spring Data MongoDB](https://docs.spring.io/spring-data/mongodb/docs/current/reference/html/)
- [React Documentation](https://react.dev/)
- [React Router](https://reactrouter.com/)
- [MongoDB Best Practices](https://www.mongodb.com/docs/manual/administration/production-notes/)
