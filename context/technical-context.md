# Technical Context: Splitwise-Lite

## Purpose & Context

**Splitwise-Lite** is a workshop application designed for teaching AI-enabled development and refactoring practices. The codebase intentionally contains legacy patterns and code smells as learning opportunities for understanding technical debt, refactoring strategies, and modernization approaches.

**Key Point**: When you encounter seemingly non-ideal patterns in this codebase, they are deliberate teaching examples, not oversights.

---

## Tech Stack Overview

### Backend
- **Language**: Java 17
- **Framework**: Spring Boot 3.2.0
- **Database**: MongoDB 7.0 (NoSQL document store)
- **Build Tool**: Maven
- **Container Runtime**: Docker

### Frontend
- **Library**: React 18.2
- **Language**: JavaScript (ES6+)
- **HTTP Client**: Axios
- **Routing**: React Router v6
- **Build Tool**: React Scripts (Create React App)

### Infrastructure
- **Orchestration**: Docker Compose
- **Services**: 3 containers (MongoDB, Backend, Frontend)
- **Networking**: Bridge network for inter-service communication

---

## Architecture Overview

### High-Level Architecture
```
┌─────────────┐      ┌─────────────┐      ┌─────────────┐
│   Browser   │─────▶│   Frontend  │─────▶│   Backend   │
│             │      │  (React:80) │      │  (Java:8080)│
│             │◀─────│             │◀─────│             │
└─────────────┘      └─────────────┘      └─────────────┘
                                                 │
                                                 ▼
                                          ┌─────────────┐
                                          │   MongoDB   │
                                          │  (:27017)   │
                                          └─────────────┘
```

### Communication Pattern
- Frontend → Backend: RESTful HTTP/JSON over port 8080
- Backend → MongoDB: MongoDB Wire Protocol over port 27017
- CORS enabled for localhost:3000 origin

---

## Backend Technical Architecture

### Package Structure
```
com.workshop.splitwise/
├── SplitwiseApplication.java    # Spring Boot entry point
├── config/
│   └── WebConfig.java            # CORS configuration
├── controller/
│   └── GroupController.java      # REST API endpoints
├── service/
│   └── ExpenseManagerService.java # Business logic layer
├── repository/
│   ├── GroupRepository.java      # MongoDB data access (groups)
│   └── ExpenseRepository.java    # MongoDB data access (expenses)
├── model/
│   ├── Group.java                # Domain entity (document)
│   ├── Member.java               # Embedded in Group
│   ├── Expense.java              # Domain entity (document)
│   └── Split.java                # Embedded in Expense
├── dto/
│   ├── GroupDto.java             # API response objects
│   ├── MemberDTO.java
│   ├── ExpenseRequest.java
│   ├── BalanceDTO.java
│   └── SettlementDTO.java
└── util/
    └── ExpenseUtils.java         # Calculation utilities
```

### Layered Architecture (Intentionally Simplified)

**Controller Layer** (`GroupController`)
- Handles HTTP requests/responses
- Maps endpoints to service methods
- Pattern: Single controller for all group-related operations
- Legacy note: Contains validation logic (should be in service/validation layer)

**Service Layer** (`ExpenseManagerService`)
- Contains business logic
- Orchestrates operations across repositories
- Pattern: Single service class handling all operations
- Legacy note: Mixed concerns, inline validations, no separation of command/query

**Repository Layer** (`GroupRepository`, `ExpenseRepository`)
- Spring Data MongoDB interfaces
- Provides CRUD operations
- Pattern: Simple extension of `MongoRepository`
- No custom queries needed for current use cases

**Utility Layer** (`ExpenseUtils`)
- Static helper methods for calculations
- Settlement algorithm implementation
- Balance computation logic
- Legacy note: Stateless utility class pattern (pre-OOP style)

### Data Persistence Strategy

**MongoDB Collections**:
1. **`groups`** - Stores group metadata and embedded members
   - Document structure: `{ _id, name, members: [ ... ] }`
   - Members embedded as sub-documents (not normalized)
   
2. **`expenses`** - Stores expense transactions
   - Document structure: `{ _id, groupId, description, amount, paidByMemberId, splits: [ ... ] }`
   - Contains reference to groupId (manual join required)
   - Splits embedded as sub-documents

**Design Rationale**:
- Members embedded in Groups: Avoids joins, members only exist in group context
- Expenses as separate collection: Allows querying by groupId, unbounded growth
- No referential integrity: MongoDB doesn't enforce, application validates

### API Endpoints

| Method | Endpoint | Purpose |
|--------|----------|---------|
| POST   | `/api/groups` | Create new group |
| GET    | `/api/groups` | List all groups |
| POST   | `/api/groups/{id}/members` | Add member to group |
| POST   | `/api/groups/{id}/expenses` | Record expense |
| GET    | `/api/groups/{id}/balances` | Calculate member balances |
| GET    | `/api/groups/{id}/settlements` | Get settlement suggestions |

**Response Format**: JSON with appropriate HTTP status codes
- Success: 200 OK with data
- Validation Error: 400 Bad Request with message
- Not Found: Uses generic exception handling

---

## Frontend Technical Architecture

### Component Structure
```
src/
├── App.js                    # Root component, router setup
├── index.js                  # React entry point
├── components/
│   ├── GroupList.js          # Home page: displays all groups
│   └── GroupDetail.js        # Group view: expenses, balances, settlements
├── services/
│   └── api.js                # Axios API client, all backend calls
└── utils.js                  # Environment config (API URL)
```

### Routing Strategy
- **React Router v6** with browser history
- Two routes:
  - `/` → GroupList component
  - `/group/:groupId` → GroupDetail component
- No authentication/authorization (workshop scope)

### State Management
- **Pattern**: Component-level state using React hooks (`useState`, `useEffect`)
- **No global state**: Each component manages its own data
- **Data fetching**: On component mount via `useEffect`
- **Updates**: Optimistic UI updates, refetch after mutations

### API Integration
- **Service layer**: `api.js` centralizes all Axios calls
- **Base URL**: Configured via environment variable `REACT_APP_API_BASE_URL`
- **Error handling**: Basic try-catch, console logging
- **No retry logic**: Single-attempt requests

---

## Data Flow Example: Adding an Expense

1. **User Action**: Fills expense form in `GroupDetail.js`, clicks "Add Expense"
2. **Frontend**: 
   - Validates form inputs
   - Calls `api.addExpense(groupId, expenseData)`
   - Axios POST to `/api/groups/{id}/expenses`
3. **Backend Controller**: 
   - `GroupController.addExpense()` receives request
   - Delegates to `service.addExpense()`
4. **Service Layer**:
   - Validates expense data (amount, splits sum)
   - Checks group and payer exist
   - Creates `Expense` entity
5. **Repository Layer**:
   - `expenseRepository.save()` persists to MongoDB
6. **Response Flow**:
   - Saved expense returned to controller
   - Controller returns 200 OK with expense JSON
   - Frontend receives response, refetches balances
   - UI updates to show new expense

---

## Development Workflow

### Local Development Setup

**Prerequisites**:
- Docker Desktop installed and running
- Ports available: 3000 (frontend), 8080 (backend), 27017 (mongodb)

**Starting Services**:
```bash
docker compose up --build
```
This builds and starts all three services with live networking.

**Development Modes**:
1. **Full Docker**: All services in containers (production-like)
2. **Hybrid**: Backend/MongoDB in Docker, React locally (`npm start`)
   - Faster frontend iteration
   - Requires updating CORS settings

### Testing

**Backend Tests**:
- Framework: JUnit 5 + Spring Boot Test
- Location: `src/test/java/`
- Coverage: Service layer (`ExpenseManagerServiceTest`) and Utils (`ExpenseUtilsTest`)
- Run: `mvn test` or via Docker build

**Frontend Tests**:
- Framework: Jest + React Testing Library
- Location: Co-located `*.test.js` files
- Coverage: Minimal (utils only)
- Run: `npm test`

**Test Philosophy** (for this workshop):
- Focus on business logic (service/utils)
- Integration tests demonstrate Spring Boot testing patterns
- Frontend tests demonstrate React Testing Library basics

---

## Configuration Management

### Backend Configuration
**File**: `backend/src/main/resources/application.properties`

Key settings:
```properties
spring.data.mongodb.uri=${SPRING_DATA_MONGODB_URI:mongodb://localhost:27017/splitwise}
server.port=${SERVER_PORT:8080}
spring.web.cors.allowed-origins=http://localhost:3000
```

**Environment Variable Overrides**:
- `SPRING_DATA_MONGODB_URI`: MongoDB connection string
- `SERVER_PORT`: Backend API port
- Pattern: `${VAR:default}` allows Docker Compose override

### Frontend Configuration
**File**: `frontend/src/utils.js`

```javascript
export const apiUrl = process.env.REACT_APP_API_BASE_URL || 'http://localhost:8080';
```

**Build-time variable**: `REACT_APP_API_BASE_URL` baked into build

---

## Deployment Architecture

### Docker Compose Services

**MongoDB Service**:
- Image: `mongo:7.0`
- Volume: `mongo-data` for persistence
- Network: `splitwise-network`
- No authentication (workshop/dev setup)

**Backend Service**:
- Build: Custom Dockerfile (multi-stage Maven build)
- Depends on: `mongodb`
- Environment variables injected for MongoDB connection
- Health: No explicit health checks

**Frontend Service**:
- Build: Custom Dockerfile (npm build → nginx serve)
- Depends on: `backend`
- Nginx serves static React build
- Environment: API URL configured at build time

**Networking**:
- Bridge network allows service discovery by service name
- Backend connects to `mongodb://mongodb:27017` (hostname = service name)
- Frontend makes client-side requests to `localhost:8080` (browser-based)

---

## Intentional Legacy Patterns (Learning Opportunities)

This codebase contains deliberate anti-patterns for educational purposes. Understanding these helps recognize technical debt in real-world systems:

### 1. **God Class Service**
**What**: `ExpenseManagerService` handles all business operations (180+ lines)
**Pattern**: Violates Single Responsibility Principle
**Learning**: Demonstrates need for service decomposition (GroupService, ExpenseService, BalanceService)

### 2. **Validation Duplication**
**What**: Validation logic scattered across Controller, Service, and Utils
**Pattern**: DRY violation, inconsistent error handling
**Learning**: Centralized validation strategies (Bean Validation, custom validators)

### 3. **Static Utility Class**
**What**: `ExpenseUtils` with static methods for business logic
**Pattern**: Procedural programming in OOP context, hard to test/mock
**Learning**: Object-oriented alternatives (BalanceCalculator, SettlementStrategy services)

### 4. **Inline Data Transformation**
**What**: Manual DTO conversions in service methods
**Pattern**: Boilerplate, error-prone
**Learning**: Mapper pattern (MapStruct, ModelMapper)

### 5. **Mixed Concerns in Controller**
**What**: Controllers doing validation and error handling
**Pattern**: Thin controller principle violation
**Learning**: Global exception handlers, request validation interceptors

### 6. **No Domain Layer**
**What**: Anemic domain model, logic in services
**Pattern**: Transaction script instead of domain-driven design
**Learning**: Rich domain models with behavior

### 7. **Single Large API Client**
**What**: All frontend API calls in one `api.js` file
**Pattern**: Scalability issue as features grow
**Learning**: Feature-based API modules, service separation

### 8. **Component-Level State Only**
**What**: No global state management
**Pattern**: Works at small scale, prop drilling at large scale
**Learning**: Context API, Redux, Zustand for complex state

---

## Key Technical Decisions

### Why MongoDB (NoSQL)?
- **Flexibility**: Schema-less documents suit evolving workshop needs
- **Embedding**: Members in Groups shows denormalization patterns
- **Learning**: Contrast with relational databases (normalization trade-offs)

### Why Spring Data MongoDB (No Raw Queries)?
- **Simplicity**: Repository pattern provides CRUD without boilerplate
- **Convention**: Method names like `findByGroupId` auto-generate queries
- **Learning**: Demonstrates abstraction benefits and limitations

### Why Embedded Members vs. Separate Collection?
- **Access Pattern**: Members always accessed in group context
- **Simplicity**: Avoids joins in NoSQL
- **Trade-off**: Member updates require group document update, no global member identity

### Why Single Controller?
- **Scope**: Small API surface (6 endpoints) doesn't justify multiple controllers
- **Teaching**: Shows when patterns become necessary vs. premature abstraction

---

## Getting Started: Code Navigation Tips

### Finding Business Logic
1. Start with **`business-domain-context.md`** for domain understanding
2. Read **`ExpenseManagerService`** for core workflows
3. Check **`ExpenseUtils.calculateSettlements()`** for settlement algorithm

### Understanding Data Models
1. **`Group.java`** and **`Expense.java`** for MongoDB documents
2. Note `@Document` annotations (collection names)
3. Members and Splits are embedded, not separate entities

### Tracing a Request
1. Pick an endpoint in **`GroupController`**
2. Follow to service method in **`ExpenseManagerService`**
3. See repository call and MongoDB interaction
4. Check corresponding frontend call in **`api.js`**

### Frontend Component Flow
1. **`App.js`** defines routes
2. **`GroupList.js`** shows list fetching and rendering patterns
3. **`GroupDetail.js`** demonstrates complex component (forms, multiple data fetches)

---

## Common Development Tasks

### Adding a New API Endpoint
1. Add method to `GroupController` with `@GetMapping/@PostMapping`
2. Implement business logic in `ExpenseManagerService`
3. Add repository method if needed
4. Create/update DTO classes
5. Add frontend API function in `api.js`
6. Call from React component

### Modifying Domain Model
1. Update entity class (e.g., `Group.java`)
2. MongoDB schema auto-updates on next write
3. Update related DTOs for API contracts
4. Migrate existing data if schema changed (manual MongoDB operations)

### Adding Frontend Feature
1. Create component in `src/components/`
2. Add route in `App.js` if new page
3. Use `api.js` functions for data
4. Manage state with `useState`

---

## Testing Approach

### Backend Testing Strategy
- **Unit Tests**: Service and util methods with mocked dependencies
- **Integration Tests**: Repository layer with embedded MongoDB (test containers)
- **Example**: `ExpenseManagerServiceTest` shows mock-based testing

### Frontend Testing Strategy
- **Component Tests**: User interaction flows with Testing Library
- **Utility Tests**: Pure function testing (`utils.test.js`)
- **Limited Coverage**: Workshop scope, demonstrates patterns only

### Running Tests
```bash
# Backend
cd backend
mvn test

# Frontend  
cd frontend
npm test
```

---

## Debugging Tips

### Backend Debugging
- **Logs**: Spring Boot logs to console in Docker (`docker compose logs backend`)
- **MongoDB**: Connect with MongoDB Compass to `localhost:27017`
- **API Testing**: Use curl, Postman, or browser DevTools to test endpoints

### Frontend Debugging
- **React DevTools**: Browser extension for component inspection
- **Network Tab**: Monitor API calls and responses
- **Console Errors**: Check browser console for React errors

### Common Issues
1. **Port conflicts**: Check if 3000, 8080, or 27017 already in use
2. **CORS errors**: Verify `allowed-origins` matches frontend URL
3. **Container networking**: Use service names (`mongodb`, not `localhost`) in Docker

---

## Performance Considerations

### Current State (Workshop Scale)
- No pagination: Returns all groups/expenses
- No indexing: MongoDB default `_id` index only
- No caching: Fresh DB queries every request
- No connection pooling configuration: Spring Boot defaults

### Production Readiness Gaps (Intentional)
- Authentication/Authorization missing
- No input sanitization beyond basic validation
- No rate limiting
- No monitoring/observability
- Synchronous, blocking I/O throughout

**Note**: These gaps are deliberate. The application is designed for local workshop use, not production deployment.

---

## Further Learning Resources

### Understanding the Domain
- See `context/business-domain-context.md` for detailed domain concepts
- Study `ExpenseUtils.calculateSettlements()` for settlement algorithm

### Exploring Refactoring Opportunities
- Identify code smells using IDE refactoring suggestions
- Compare with modern Spring Boot best practices
- Research Domain-Driven Design patterns

### Technology Deep Dives
- Spring Boot documentation: https://spring.io/projects/spring-boot
- React documentation: https://react.dev
- MongoDB Java driver: https://mongodb.github.io/mongo-java-driver/

---

## Questions for Understanding

As you explore the codebase, consider:
1. Why might embedded documents be better/worse than references?
2. How would you add authentication without breaking existing features?
3. What would break if expenses became very large (10,000+ per group)?
4. How could the settlement algorithm be improved for edge cases?
5. What patterns would you refactor first and why?

These questions guide exploration and deeper learning about architectural trade-offs.
