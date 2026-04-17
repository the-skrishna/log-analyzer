# Business Domain Context: Splitwise-Lite

## Overview

**Splitwise-Lite** is an expense-sharing application designed to simplify group expense management and settlement. The service allows users to track shared expenses among group members and automatically calculates who owes whom, providing optimized settlement suggestions to minimize the number of transactions required.

### Business Purpose
The application solves the common problem of managing shared expenses in group scenarios (trips, roommates, team outings, etc.) by:
- Recording who paid for what
- Tracking how expenses should be split among participants
- Calculating net balances for each member
- Suggesting optimal payment settlements using a minimum transfer algorithm

---

## Core Domain Concepts

### 1. **Group**
A collection of people who share expenses together.
- **Business Identity**: Unique ID and name
- **Purpose**: Container for members and their shared expenses
- **Lifecycle**: Created empty, populated with members, accumulates expenses over time
- **Examples**: "Goa Trip", "Apartment 4B Roommates", "Team Lunch Group"

### 2. **Member**
An individual participant within a group.
- **Business Identity**: Unique ID, name, and optional email
- **Scope**: Exists only within a group context (not a global user entity)
- **Uniqueness**: Names must be unique within a group to avoid confusion
- **Note**: Members are embedded within groups, not separate entities

### 3. **Expense**
A financial transaction where one member pays on behalf of the group.
- **Key Attributes**:
  - Description (e.g., "Hotel booking", "Dinner at restaurant")
  - Total amount paid
  - Payer (the member who made the payment)
  - Splits (how the expense is divided among members)
- **Business Rule**: The sum of all splits must equal the total expense amount

### 4. **Split**
Represents an individual member's share of an expense.
- **Composition**: Member ID + Amount owed
- **Flexibility**: Supports unequal splits (e.g., 60/40, custom amounts)
- **Validation**: All split amounts must be positive and sum to the expense total

### 5. **Balance**
The net position of a member across all expenses in a group.
- **Positive Balance**: Member has paid more than they owe (is owed money)
- **Negative Balance**: Member owes money to the group
- **Zero Balance**: Member is settled up
- **Calculation**: Sum of payments made minus sum of splits owed

### 6. **Settlement**
A recommended payment to minimize the number of transactions needed to settle all balances.
- **Algorithm**: Uses a greedy matching approach to pair debtors with creditors
- **Optimization Goal**: Minimize total number of transfers
- **Output**: List of "Person A pays Person B: Amount" instructions

---

## Business Rules & Validation

### Group Management
- Group names cannot be empty
- Groups can be created without members initially
- Member names must be unique within a group
- Members cannot be removed once added (to preserve expense history integrity)

### Expense Recording
- **Amount Validation**: Must be positive (> 0)
- **Description**: Required, cannot be empty
- **Payer Validation**: Must be an existing member of the group
- **Split Validation**: 
  - At least one split required
  - All split members must exist in the group
  - Split amounts must be positive
  - Total of splits must equal expense amount (with 0.01 tolerance for rounding)

### Balance Calculation
- Balances are calculated dynamically from all expenses
- Payer receives positive balance (credit) equal to expense amount
- Split participants receive negative balance (debit) equal to their split amount
- All amounts rounded to 2 decimal places for currency precision

### Settlement Algorithm
- Only members with non-zero balances participate in settlements
- Tolerance of ±0.01 used to determine "zero" (accounts for floating-point precision)
- Greedy approach: Match largest debtor with largest creditor iteratively
- Result minimizes transaction count but may not be globally optimal

---

## Data Model

### Storage Strategy
- **Database**: MongoDB (document-oriented NoSQL)
- **Collections**: 
  - `groups` - Stores group data with embedded members
  - `expenses` - Stores individual expense records

### Entity Relationships
```
Group (1) ←→ (N) Member (embedded)
Group (1) ←→ (N) Expense (referenced by groupId)
Expense (1) ←→ (N) Split (embedded)
```

### Key Design Decisions
- **Members are embedded** in Groups for simplicity (not normalized)
- **Expenses are separate documents** to allow querying by group
- **No user authentication** - simplified for workshop purposes
- **IDs are UUIDs** for members; MongoDB ObjectIds for groups/expenses

---

## API Capabilities

### Group Operations
- **Create Group**: Initialize a new expense-sharing group
- **List Groups**: Retrieve all groups in the system
- **Add Member**: Add a participant to an existing group

### Expense Management
- **Add Expense**: Record a new shared expense with custom splits

### Financial Insights
- **Get Balances**: View current net position of all group members
- **Get Settlements**: Receive optimized payment instructions to settle all debts

### Integration Points
- All endpoints exposed via REST API at `/api/groups`
- CORS enabled for `http://localhost:3000` (frontend application)
- JSON request/response format

---

## External Dependencies

### Database: MongoDB
- **Version**: 7.0
- **Connection**: Via Spring Data MongoDB
- **URI**: Configurable via `SPRING_DATA_MONGODB_URI` environment variable
- **Default**: `mongodb://localhost:27017/splitwise`
- **Collections Created**: `groups`, `expenses`

### No Other External Integrations
- This is a **standalone service** with no upstream or downstream microservices
- No payment gateway integrations
- No email/notification services
- No external authentication providers

---

## Technical Architecture

### Technology Stack
- **Backend**: Java 17, Spring Boot 3.x
- **Framework**: Spring Web, Spring Data MongoDB
- **Frontend**: React (JavaScript), React Router
- **Infrastructure**: Docker Compose for local development
- **Testing**: JUnit 5, Maven Surefire

### Application Structure
- **Layered Architecture**: Controller → Service → Repository
- **Design Pattern**: Service layer contains business logic
- **Data Access**: Spring Data MongoDB repositories (interface-based)
- **Validation**: Mixed between controller and service layers (see Code Quality Notes)

### Deployment Model
- **Container-Based**: 3 Docker containers orchestrated via Docker Compose
  - `splitwise-mongodb`: Database server
  - `splitwise-backend`: Java Spring Boot API (port 8080)
  - `splitwise-frontend`: React UI (port 3000)
- **Network**: Shared bridge network for inter-container communication
- **Data Persistence**: MongoDB data persisted via Docker volumes

---

## Key Business Flows

### 1. Creating a Group and Adding Members
```
User → Create Group "Weekend Trip"
     → Add Member "Alice" (alice@example.com)
     → Add Member "Bob" (bob@example.com)
     → Add Member "Charlie" (charlie@example.com)
```

### 2. Recording an Expense
```
User → Add Expense to "Weekend Trip"
     → Description: "Hotel Booking"
     → Amount: ₹3000
     → Paid By: Alice
     → Split: Alice (₹1000), Bob (₹1000), Charlie (₹1000)
     
System → Validates splits sum to ₹3000
       → Saves expense
       → Updates balances:
          * Alice: +₹3000 (paid) - ₹1000 (owes) = +₹2000
          * Bob: -₹1000
          * Charlie: -₹1000
```

### 3. Viewing Balances and Settlements
```
User → Request Balances for "Weekend Trip"
System → Calculates from all expenses:
       → Alice: +₹2000 (is owed)
       → Bob: -₹1000 (owes)
       → Charlie: -₹1000 (owes)

User → Request Settlements
System → Optimizes transfers:
       → Bob pays Alice ₹1000
       → Charlie pays Alice ₹1000
       (2 transactions instead of potentially more complex scenarios)
```

---

## Important Business Considerations

### Currency & Precision
- **No Currency Field**: Amounts are stored as doubles without currency designation
- **Assumption**: All amounts within a group use the same currency
- **Rounding**: All calculations rounded to 2 decimal places
- **Tolerance**: ±0.01 tolerance for floating-point comparison

### Data Integrity
- **No Deletion**: Members and expenses cannot be deleted (by design)
  - Ensures historical accuracy
  - Prevents orphaned references
- **No Updates**: Expenses cannot be modified after creation
  - In production, this would require audit trails
  - For workshop: keeps complexity low

### Limitations & Simplifications
- **No Authentication**: Anyone can access any group
- **No Authorization**: No ownership or permission model
- **Single Database**: All groups in one MongoDB instance
- **In-Memory Calculations**: Balances calculated on-demand, not cached
- **No Pagination**: All groups/expenses returned in single response

### Settlement Algorithm Trade-offs
- **Greedy Approach**: Fast but not always globally optimal
- **Minimum Transfers**: Focuses on reducing transaction count, not amounts
- **Deterministic**: Same balances always produce same settlements (sorted consistently)
- **Practical**: Good enough for most real-world scenarios

---

## Code Quality Notes

⚠️ **Important for New Team Members**: This codebase intentionally contains legacy patterns and code smells as part of a workshop on AI-assisted refactoring. Do not be alarmed by:

- **God Classes**: `ExpenseManagerService` handles too many responsibilities
- **Mixed Concerns**: Validation logic scattered between controller, service, and utils
- **Duplicate Code**: Similar validation patterns repeated across layers
- **Magic Numbers**: Hardcoded values (0.01 tolerance, 100 for rounding)
- **Static Utilities**: `ExpenseUtils` uses static methods instead of dependency injection
- **Manual Mapping**: DTOs converted manually instead of using MapStruct/ModelMapper

These are **intentional teaching points** for refactoring exercises, not production-ready patterns.

---

## Workshop Context

This application serves as a **learning platform** for AI-enabled development practices:
- Demonstrates refactoring opportunities with AI assistance
- Provides working functionality to validate refactoring results
- Includes comprehensive tests to ensure behavior preservation
- Balances simplicity (understandable) with complexity (enough to refactor)

**For Production Use**: This codebase would require significant hardening around security, data validation, error handling, monitoring, and architectural improvements.

---

## Getting Started Checklist for New Team Members

- [ ] Read this document thoroughly
- [ ] Run `docker compose up --build` to start the application
- [ ] Access UI at http://localhost:3000 and create a test group
- [ ] Review the API endpoints in [GroupController.java](backend/src/main/java/com/workshop/splitwise/controller/GroupController.java)
- [ ] Examine the domain models in [backend/src/main/java/com/workshop/splitwise/model](backend/src/main/java/com/workshop/splitwise/model)
- [ ] Study the settlement algorithm in [ExpenseUtils.java](backend/src/main/java/com/workshop/splitwise/util/ExpenseUtils.java)
- [ ] Run tests: `cd backend && ./mvnw test`
- [ ] Review [WORKSHOP_GUIDE.md](WORKSHOP_GUIDE.md) for refactoring exercises

---

## Support & Questions

For questions about business logic or domain concepts, refer to:
- **Test Cases**: See expected behavior in `ExpenseManagerServiceTest.java` and `ExpenseUtilsTest.java`
- **API Documentation**: See inline comments in `GroupController.java`
- **Workshop Guide**: See [WORKSHOP_GUIDE.md](WORKSHOP_GUIDE.md) for common scenarios

**Key Contact Areas**:
- Business logic: `ExpenseManagerService.java`
- Settlement algorithm: `ExpenseUtils.calculateSettlements()`
- Data validation: Scattered (needs refactoring!)
- API contracts: `GroupController.java` + DTOs
