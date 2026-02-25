# Splitwise

A Spring Boot implementation of an expense-splitting application (similar to Splitwise). The project defines a robust relational data model to track shared expenses across groups of users.

---

## Table of Contents

- [Overview](#overview)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Data Model](#data-model)
- [Entity Relationships](#entity-relationships)
- [How It Works](#how-it-works)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [What's Implemented vs. What's Pending](#whats-implemented-vs-whats-pending)

---

## Overview

This application tracks shared expenses between users organized into groups. It models:

- **Users** who participate in groups and share expenses
- **Groups** that organize users and their expenses
- **Expenses** that record who paid and how much each person owes
- **Balance settlement** through `PAYMENT`-type expenses that record when users settle their debts

---

## Tech Stack

| Technology | Version | Purpose |
|---|---|---|
| Java | 17 | Language |
| Spring Boot | 3.1.4 | Application framework |
| Spring Data JPA | - | ORM and data access |
| Hibernate | - | JPA implementation |
| MySQL | - | Relational database |
| Lombok | - | Boilerplate code generation |
| Maven | - | Build tool |

---

## Architecture

The project follows a **layered architecture** and is currently in the **model/data layer** stage:

```
┌───────────────────────────┐
│   Controller Layer        │  ← (Not yet implemented - REST API)
├───────────────────────────┤
│   Service Layer           │  ← (Not yet implemented - Business Logic)
├───────────────────────────┤
│   Repository Layer        │  ← (Not yet implemented - Spring Data JPA)
├───────────────────────────┤
│   Model Layer             │  ← IMPLEMENTED (Entities + Enums)
├───────────────────────────┤
│   MySQL Database          │  ← Connected via Spring Data JPA/Hibernate
└───────────────────────────┘
```

### Design Patterns Used

- **`@MappedSuperclass` (Superclass Inheritance):** `BaseModel` provides `id`, `createdAt`, and `lastModifiedAt` to all entities without creating its own database table.
- **Bridge Entity Pattern:** `ExpenseUser` acts as a junction entity between `Expense` and `User`, carrying extra attributes (`amount` and `expenseUserType`). This elegantly solves the "many-to-many with extra attributes" problem that databases can't store as a plain Java Map.
- **JPA Auditing:** `@AuditingEntityListener` auto-populates `createdAt` and `lastModifiedAt` timestamps.
- **Enum Type Safety:** `ExpenseType` and `ExpenseUserType` prevent invalid states.

---

## Data Model

### BaseModel (Abstract Superclass)

All entities extend `BaseModel`, which provides common audit fields.

| Field | Type | Description |
|---|---|---|
| `id` | `Long` | Auto-generated primary key |
| `createdAt` | `Date` | Auto-set on entity creation |
| `lastModifiedAt` | `Date` | Auto-updated on every modification |

---

### User

Represents a person in the system.

| Field | Type | Description |
|---|---|---|
| `name` | `String` | Display name |
| `phoneNumber` | `String` | Contact number |
| `password` | `String` | Authentication credential |

**DB Table:** `users`

---

### Group

Represents a group of users who share expenses together (e.g., "Roommates", "Goa Trip").

| Field | Type | Description |
|---|---|---|
| `name` | `String` | Group name |
| `members` | `List<User>` | All users in the group (many-to-many) |
| `expenses` | `List<Expense>` | All expenses in the group (one-to-many) |
| `createdBy` | `User` | The admin/creator of the group |

**DB Table:** `usergroup`

---

### Expense

Represents a single expense transaction within a group.

| Field | Type | Description |
|---|---|---|
| `description` | `String` | What the expense is for (e.g., "Dinner") |
| `amount` | `int` | Total amount of the expense |
| `createdBy` | `User` | User who created/paid for the expense |
| `expenseType` | `ExpenseType` | `NORMAL` (real expense) or `PAYMENT` (settlement) |
| `group` | `Group` | The group this expense belongs to |
| `expenseUsers` | `List<ExpenseUser>` | Per-user breakdown of payments and dues |

**DB Table:** `expense`

---

### ExpenseUser (Bridge Entity)

This is the key entity that tracks **who paid what** and **who owes what** for each expense. It replaces a Java `Map<User, Amount>` (which can't be stored directly in a database).

| Field | Type | Description |
|---|---|---|
| `expense` | `Expense` | The expense this record belongs to |
| `user` | `User` | The user this record is about |
| `amount` | `int` | Amount the user paid or owes |
| `expenseUserType` | `ExpenseUserType` | `PAID_BY` or `HAD_TO_PAY` |

**DB Table:** `expense_user`

**Example for a $30 coffee expense paid by User A, split equally:**
```
ExpenseUser: { user=User_A, amount=30, type=PAID_BY     }
ExpenseUser: { user=User_A, amount=10, type=HAD_TO_PAY  }
ExpenseUser: { user=User_B, amount=10, type=HAD_TO_PAY  }
ExpenseUser: { user=User_C, amount=10, type=HAD_TO_PAY  }
```

---

### Enums

#### ExpenseType
```
NORMAL   → A real expense (e.g., dinner, groceries)
PAYMENT  → A settlement payment between two users to clear debt
```

#### ExpenseUserType
```
PAID_BY     → This user paid this amount in the expense
HAD_TO_PAY  → This user owes this amount from the expense
```

---

## Entity Relationships

```
┌─────────────┐        ┌──────────────┐        ┌─────────────────┐
│    User     │◄───────│    Group     │        │   ExpenseUser   │
│─────────────│  M:M   │──────────────│        │─────────────────│
│ id          │ (mbrs) │ id           │        │ id              │
│ name        │        │ name         │        │ user      (FK)  │
│ phoneNumber │        │ createdBy(FK)│        │ expense   (FK)  │
│ password    │        │              │        │ amount          │
└─────────────┘        └──────┬───────┘        │ type (enum)     │
       ▲                      │ 1:M            └────────┬────────┘
       │                      ▼                         │ M:1
       │               ┌──────────────┐                 ▼
       │ M:1           │   Expense    │◄────────────────┘
       └───────────────│──────────────│    1:M
        (createdBy)    │ id           │
                       │ description  │
                       │ amount       │
                       │ createdBy(FK)│
                       │ expenseType  │
                       │ group   (FK) │
                       └──────────────┘
```

| Relationship | Type | Description |
|---|---|---|
| User ↔ Group | Many-to-Many | A user can be in many groups; a group has many members |
| Group → Expense | One-to-Many | A group can have many expenses |
| Expense → ExpenseUser | One-to-Many | An expense has many per-user breakdown records |
| ExpenseUser → User | Many-to-One | Each breakdown record points to one user |
| ExpenseUser → Expense | Many-to-One | Each breakdown record belongs to one expense |
| Group → User (createdBy) | Many-to-One | Many groups can be created by one user |
| Expense → User (createdBy) | Many-to-One | Many expenses can be created by one user |

---

## How It Works

### Creating an Expense

1. A user in a group pays for something (e.g., User A pays $90 for dinner for 3 people).
2. An `Expense` record is created: `{ description="Dinner", amount=90, expenseType=NORMAL, group=GroupX, createdBy=UserA }`.
3. `ExpenseUser` records are created:
   - `{ user=UserA, amount=90, type=PAID_BY }` — A paid $90
   - `{ user=UserA, amount=30, type=HAD_TO_PAY }` — A owes $30 of their own share
   - `{ user=UserB, amount=30, type=HAD_TO_PAY }` — B owes $30
   - `{ user=UserC, amount=30, type=HAD_TO_PAY }` — C owes $30

### Calculating Balances (Intended Flow)

1. Fetch all `NORMAL` expenses for a group.
2. For each expense, compute net per-user:
   - Credit each user for what they `PAID_BY`.
   - Debit each user for what they `HAD_TO_PAY`.
3. Compute pairwise balances across all expenses.
4. Run a **greedy debt-simplification algorithm** to minimize the number of transactions needed to settle all debts.

### Settling Debts

1. User B pays User A $30 to settle their debt.
2. A `PAYMENT`-type `Expense` is recorded:
   - `{ description="Settlement: B pays A", amount=30, expenseType=PAYMENT }`.
3. Corresponding `ExpenseUser` records mark User B as `PAID_BY` and User A as `HAD_TO_PAY`.
4. Future balance calculations exclude or cancel out `PAYMENT` expenses, reflecting the cleared debt.

---

## Project Structure

```
Splitwise/
├── src/
│   ├── main/
│   │   ├── java/com/shlok/splitwise/
│   │   │   ├── SplitwiseApplication.java       # Spring Boot entry point
│   │   │   └── models/
│   │   │       ├── BaseModel.java              # Abstract superclass with audit fields
│   │   │       ├── User.java                   # User entity
│   │   │       ├── Group.java                  # Group entity
│   │   │       ├── Expense.java                # Expense entity
│   │   │       ├── ExpenseUser.java            # Bridge entity (who paid/owes what)
│   │   │       ├── ExpenseType.java            # Enum: NORMAL | PAYMENT
│   │   │       └── ExpenseUserType.java        # Enum: PAID_BY | HAD_TO_PAY
│   │   └── resources/
│   │       └── application.properties          # App configuration (DB, JPA, etc.)
│   └── test/
│       └── java/com/shlok/splitwise/
│           └── SplitwiseApplicationTests.java  # Context load test
└── pom.xml                                     # Maven build file
```

---

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.8+
- MySQL 8+ running locally

### Database Setup

Create a MySQL database:
```sql
CREATE DATABASE splitwise;
```

### Configuration

Add your database credentials to `src/main/resources/application.properties`:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/splitwise
spring.datasource.username=your_username
spring.datasource.password=your_password
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

### Run

```bash
mvn spring-boot:run
```

Hibernate will automatically create the database tables based on the JPA entity definitions.

---

## What's Implemented vs. What's Pending

### Implemented
- [x] `BaseModel` — audit fields (id, createdAt, lastModifiedAt)
- [x] `User` entity
- [x] `Group` entity with member management
- [x] `Expense` entity with type classification
- [x] `ExpenseUser` bridge entity for per-user amount tracking
- [x] `ExpenseType` enum (NORMAL, PAYMENT)
- [x] `ExpenseUserType` enum (PAID_BY, HAD_TO_PAY)
- [x] Full JPA relationship mapping (bidirectional, with `mappedBy`)
- [x] Entity auditing

### Pending
- [ ] Repository interfaces (Spring Data JPA)
- [ ] Service layer with business logic
- [ ] Balance calculation algorithm
- [ ] Debt simplification / settlement algorithm
- [ ] REST API Controllers
- [ ] Request/Response DTOs
- [ ] Input validation
- [ ] Exception handling
- [ ] Authentication & Authorization
- [ ] Unit and integration tests