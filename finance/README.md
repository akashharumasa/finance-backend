# Finance Data Processing and Access Control Backend

A production-ready REST API for a finance dashboard system, built with **Spring Boot 3**, **MySQL**, and **JWT authentication**. The system manages financial records, enforces role-based access control across three user tiers, and exposes analytics endpoints for a frontend dashboard.

---

## Table of Contents

- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Getting Started](#getting-started)
- [Default Credentials](#default-credentials)
- [Role Permission Matrix](#role-permission-matrix)
- [API Reference](#api-reference)
  - [Authentication](#authentication)
  - [User Management](#user-management)
  - [Finance Records](#finance-records)
  - [Search & Filter](#search--filter)
  - [Soft Delete & Restore](#soft-delete--restore)
  - [Dashboard Analytics](#dashboard-analytics)
- [Error Handling](#error-handling)
- [Data Models](#data-models)
- [Design Decisions & Assumptions](#design-decisions--assumptions)
- [Running the Test Suite](#running-the-test-suite)

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.3.5 |
| Security | Spring Security 6 + JWT (jjwt 0.12.3) |
| Persistence | Spring Data JPA + Hibernate |
| Database | MySQL 8 |
| Validation | Jakarta Bean Validation |
| Build | Maven |
| Utilities | Lombok |
| API Docs | SpringDoc OpenAPI (Swagger UI) |

---

## Architecture

```
src/main/java/com/vignesh/finance/
├── config/
│   ├── DataInitializer.java        # Seeds roles + default admin on startup
│   ├── JwtAuthenticationFilter.java # Validates JWT on every request
│   └── SecurityConfig.java         # URL-level access rules, entry points
├── controller/
│   ├── AuthController.java
│   ├── UserController.java
│   ├── FinanceRecordController.java
│   └── DashboardController.java
├── service/
│   ├── AuthService.java
│   ├── UserService.java
│   ├── FinanceRecordService.java
│   ├── DashboardService.java
│   └── AuditLogService.java        # Records every write operation
├── entity/                         # JPA entities
├── dto/request|response/           # Input/output DTOs (no entity leakage)
├── repository/                     # Spring Data JPA interfaces
├── enums/                          # RoleType, UserStatus, TransactionType
├── exception/                      # Custom exceptions + GlobalExceptionHandler
└── security/                       # JwtUtils, UserDetailsImpl
```

The application follows a strict **Controller → Service → Repository** layered architecture. All request/response shapes use DTOs — JPA entities are never exposed directly.

---

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.8+
- MySQL 8 running locally

### 1. Configure the database

Create the database (the app can do this automatically if the user has `CREATE` privileges):

```sql
CREATE DATABASE finance_db;
```

### 2. Update `application.properties`

```properties
# src/main/resources/application.properties
spring.datasource.url=jdbc:mysql://localhost:3306/finance_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=your_password_here
```

### 3. Build and run

```bash
# Build (skip tests — tests require a running server)
mvn clean package -DskipTests

# Run
java -jar target/finance-0.0.1-SNAPSHOT.jar
```

The server starts on **`http://localhost:8080`**.

On first startup, `DataInitializer` automatically:
- Creates the three roles (`ADMIN`, `ANALYST`, `VIEWER`) in the database
- Creates a default admin user if no users exist

### 4. Verify

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

You should receive a JWT token in the response.

---

## Default Credentials

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | ADMIN |

> **Note:** Change the default password before deploying to any shared environment.

---

## Role Permission Matrix

| Endpoint Group | VIEWER | ANALYST | ADMIN |
|---|:---:|:---:|:---:|
| `POST /api/auth/login` | ✅ | ✅ | ✅ |
| `GET /api/dashboard/**` | ✅ | ✅ | ✅ |
| `GET /api/finance` (list + search) | ❌ | ✅ | ✅ |
| `GET /api/finance/{id}` | ❌ | ✅ | ✅ |
| `POST /api/finance/create` | ❌ | ❌ | ✅ |
| `PUT /api/finance/update/{id}` | ❌ | ❌ | ✅ |
| `DELETE /api/finance/delete/{id}` | ❌ | ❌ | ✅ |
| `GET /api/finance/deleted` | ❌ | ❌ | ✅ |
| `POST /api/finance/restore/{id}` | ❌ | ❌ | ✅ |
| `GET /api/users` | ❌ | ❌ | ✅ |
| `POST /api/users` | ❌ | ❌ | ✅ |
| `PUT /api/users/{id}` | ❌ | ❌ | ✅ |
| `DELETE /api/users/{id}` | ❌ | ❌ | ✅ |

❌ returns `403 Forbidden` for authenticated users without the required role.  
Unauthenticated requests (no/invalid JWT) return `401 Unauthorized`.

---

## API Reference

All protected endpoints require the header:
```
Authorization: Bearer <jwt_token>
```

---

### Authentication

#### POST `/api/auth/login`
Login and receive a JWT token. Public — no token required.

**Request body:**
```json
{
  "username": "admin",
  "password": "admin123"
}
```

**Response `200 OK`:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "id": 1,
  "username": "admin",
  "email": "admin@finance.com",
  "roles": ["ROLE_ADMIN"]
}
```

**Error responses:**
- `400` — missing username or password
- `401` — wrong credentials
- `401` — account is inactive

---

### User Management

> All endpoints require **ADMIN** role.

#### POST `/api/users`
Create a new user.

**Request body:**
```json
{
  "username": "john_analyst",
  "email": "john@company.com",
  "password": "secure123",
  "roles": ["ANALYST"]
}
```
Valid roles: `VIEWER`, `ANALYST`, `ADMIN`

**Response `201 Created`:**
```json
{
  "id": 2,
  "username": "john_analyst",
  "email": "john@company.com",
  "status": "ACTIVE",
  "roles": ["ANALYST"],
  "createdAt": "2024-01-15T10:30:00"
}
```

**Validation rules:**
- `username`: 3–20 characters, letters/numbers/underscores only
- `email`: valid email format, must be unique
- `password`: minimum 6 characters
- `roles`: at least one, must be `VIEWER`/`ANALYST`/`ADMIN`

---

#### GET `/api/users?page=0&size=10`
List all users with pagination.

**Response `200 OK`:**
```json
{
  "content": [ ... ],
  "totalElements": 3,
  "totalPages": 1,
  "pageNumber": 0
}
```

---

#### GET `/api/users/{id}`
Get a single user by ID. Returns `404` if not found.

---

#### PUT `/api/users/{id}`
Update a user's username, email, status, or roles. All fields are optional.

**Request body (partial update supported):**
```json
{
  "status": "INACTIVE"
}
```
```json
{
  "roles": ["ADMIN"],
  "email": "newemail@company.com"
}
```

Valid status values: `ACTIVE`, `INACTIVE`

---

#### DELETE `/api/users/{id}`
Hard-delete a user. Two safety guards are enforced:

1. **Last-admin guard** — cannot delete the only remaining admin account
2. **Self-delete guard** — an admin cannot delete their own account

Both return `400 Bad Request` with a descriptive message.

---

### Finance Records

#### POST `/api/finance/create` — ADMIN only
Create a new financial record.

**Request body:**
```json
{
  "amount": 5000.00,
  "type": "INCOME",
  "category": "Salary",
  "transactionDate": "2024-01-15",
  "description": "Monthly salary"
}
```

Valid types: `INCOME`, `EXPENSE`

**Response `201 Created`:**
```json
{
  "id": 1,
  "amount": 5000.00,
  "type": "INCOME",
  "category": "Salary",
  "transactionDate": "2024-01-15",
  "description": "Monthly salary",
  "createdBy": "admin",
  "createdAt": "2024-01-15T09:00:00"
}
```

**Validation rules:**
- `amount`: required, must be positive (> 0)
- `type`: required, must be `INCOME` or `EXPENSE`
- `category`: required, non-blank
- `transactionDate`: required

---

#### GET `/api/finance?page=0&size=10` — ANALYST + ADMIN
List all active (non-deleted) records with pagination.

**Response `200 OK`:**
```json
{
  "content": [ ... ],
  "totalElements": 10,
  "totalPages": 1,
  "pageNumber": 0,
  "pageSize": 10
}
```

---

#### GET `/api/finance/{id}` — ANALYST + ADMIN
Get a single record by ID. Returns `404` if not found or deleted.

---

#### PUT `/api/finance/update/{id}` — ADMIN only
Replace all fields of a record. Returns `404` if not found.

---

### Search & Filter

#### GET `/api/finance/search` — ANALYST + ADMIN

All parameters are optional and fully combinable:

| Parameter | Type | Example |
|---|---|---|
| `type` | `INCOME` \| `EXPENSE` | `?type=INCOME` |
| `category` | string | `?category=Food` |
| `startDate` | `YYYY-MM-DD` | `?startDate=2024-01-01` |
| `endDate` | `YYYY-MM-DD` | `?endDate=2024-01-31` |
| `searchText` | string | `?searchText=salary` |
| `page` | int (default 0) | `?page=0` |
| `size` | int (default 10) | `?size=20` |

**Example — combined filter:**
```
GET /api/finance/search?type=EXPENSE&startDate=2024-01-01&endDate=2024-01-31&page=0&size=10
```

**Validation:** `endDate` must not be before `startDate` — returns `400` with a descriptive error.

---

### Soft Delete & Restore

Records are **never permanently deleted** via the normal delete endpoint. Instead, a `is_deleted` flag is set and the record is hidden from all standard queries. Only admins can view and restore deleted records.

#### DELETE `/api/finance/delete/{id}` — ADMIN only
Soft-delete a record (sets `is_deleted = true`, records `deleted_at` timestamp).

#### GET `/api/finance/deleted` — ADMIN only
List all soft-deleted records.

#### POST `/api/finance/restore/{id}` — ADMIN only
Restore a previously deleted record back to the active list.

---

### Dashboard Analytics

> All endpoints accessible to **all authenticated roles** (VIEWER, ANALYST, ADMIN).

#### GET `/api/dashboard/summary`
Returns aggregated financial overview.

```json
{
  "totalIncome": 15000.00,
  "totalExpense": 4200.00,
  "netBalance": 10800.00,
  "categoryWiseTotals": {
    "Salary": 10000.00,
    "Freelance": 5000.00,
    "Food": 1200.00
  },
  "totalRecords": 12
}
```

#### GET `/api/dashboard/category-wise`
Returns total amounts grouped by category.

```json
{
  "categoryTotals": {
    "Salary": 10000.00,
    "Food": 1200.00,
    "Transport": 800.00
  }
}
```

#### GET `/api/dashboard/trends`
Returns monthly income/expense totals for charting.

```json
{
  "trends": [
    { "year": 2024, "month": 1, "total": 5000.00, "type": "INCOME" },
    { "year": 2024, "month": 1, "total": 1200.00, "type": "EXPENSE" }
  ]
}
```

#### GET `/api/dashboard/recent?limit=5`
Returns the most recent `n` financial records (default: 5).

```json
{
  "recentActivity": [
    {
      "id": 12,
      "amount": 3000.00,
      "type": "INCOME",
      "category": "Freelance",
      "transactionDate": "2024-02-10",
      "createdBy": "admin",
      "createdAt": "2024-02-10T14:22:00"
    }
  ]
}
```

---

## Error Handling

All error responses use a consistent JSON shape:

```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Username is already taken!",
  "path": "/api/users"
}
```

| HTTP Status | When it's returned |
|---|---|
| `400 Bad Request` | Validation failure, duplicate username/email, invalid date range, business rule violation |
| `401 Unauthorized` | Missing/invalid/expired JWT token, wrong credentials, inactive account |
| `403 Forbidden` | Authenticated user lacks the required role |
| `404 Not Found` | Requested resource does not exist |
| `500 Internal Server Error` | Unexpected server error |

For `400` validation failures, a `details` map is included:
```json
{
  "status": 400,
  "error": "Validation Failed",
  "message": "Invalid input data",
  "details": {
    "amount": "Amount must be positive",
    "category": "Category is required"
  }
}
```

---

## Data Models

### User
| Field | Type | Notes |
|---|---|---|
| `id` | Long | Auto-generated |
| `username` | String | Unique, 3–20 chars, alphanumeric + underscore |
| `email` | String | Unique, valid email format |
| `password` | String | BCrypt hashed, never returned in responses |
| `status` | Enum | `ACTIVE` or `INACTIVE` |
| `roles` | Set\<Role\> | Many-to-many join table |
| `createdAt` | LocalDateTime | Set on persist |

### FinanceRecord
| Field | Type | Notes |
|---|---|---|
| `id` | Long | Auto-generated |
| `amount` | BigDecimal | Positive, non-null |
| `type` | Enum | `INCOME` or `EXPENSE` |
| `category` | String | Non-blank |
| `transactionDate` | LocalDate | Required |
| `description` | String | Optional |
| `createdBy` | String | Username of creating admin |
| `isDeleted` | boolean | Soft delete flag |
| `deletedAt` | LocalDateTime | Set on soft delete |
| `createdAt` / `updatedAt` | LocalDateTime | Auto-managed by Hibernate |

### JWT Token
- Algorithm: `HMAC-SHA256`
- Expiry: **24 hours** (`86400000 ms`)
- Carried in `Authorization: Bearer <token>` header

---

## Design Decisions & Assumptions

**1. Admin-only record creation**
The assignment states "Admin can create, update, and manage records." Analysts are read-only for records — they can view and search but not write. This is enforced at both the URL-security level and with `@PreAuthorize` on each controller method (defence in depth).

**2. Soft delete over hard delete**
Finance records use soft delete (`is_deleted` flag + `deleted_at` timestamp). This preserves an audit trail of all transactions, which is critical in financial systems. The `@SQLDelete` and `@Where` Hibernate annotations ensure deleted records are transparently excluded from all standard queries.

**3. Dashboard open to all roles**
A VIEWER role exists specifically to give read-only access to the dashboard. This allows stakeholders (e.g., executives) to see summaries without accessing raw transaction data.

**4. Pagination on all list endpoints**
Every endpoint returning a list supports `page` and `size` query parameters with sensible defaults (`page=0`, `size=10`). This prevents large datasets from causing performance issues.

**5. Audit logging**
Every create, update, and delete action is recorded in an `audit_logs` table via `AuditLogService`. This goes beyond the assignment requirements but reflects real-world financial system needs.

**6. No registration endpoint**
User self-registration is intentionally absent. In a finance system, accounts are provisioned by an admin — public sign-up would be a security risk. The only way to create users is via `POST /api/users` with a valid admin token.

**7. Stateless authentication**
The API is fully stateless — no server-side sessions. JWT tokens carry all identity information. This makes the backend horizontally scalable.

**8. Database: MySQL**
MySQL was chosen for production-grade relational integrity and its ubiquity in enterprise Java stacks. The schema is managed via Hibernate `ddl-auto=update` for development convenience.

---

## Running the Test Suite

The project includes a Postman collection (`Finance_API_Tests_FIXED_v3.json`) with **53 requests and 93 test assertions** covering:

- Authentication flows (valid/invalid login, inactive user, missing token)
- Full user management lifecycle (create, read, update, deactivate, reactivate, delete)
- Finance record CRUD with validation edge cases
- Search and filter with combined parameters
- Soft delete and restore
- Dashboard analytics
- Role-based access control for all three roles

### Steps to run

1. Start the server (`java -jar target/finance-0.0.1-SNAPSHOT.jar`)
2. Import `Finance_API_Tests_FIXED_v3.json` into Postman
3. Set the collection variable `baseUrl` to `http://localhost:8080`
4. Run the collection using the **Collection Runner**

> **Important:** Each test run creates and deletes test users, but finance records created during the run persist in the database. If running against a persistent MySQL database, restart the server (which triggers `DataInitializer`) or clear the `finance_records` table between runs to ensure a clean state.

### Swagger UI

Interactive API documentation is available at:
```
http://localhost:8080/swagger-ui/index.html
```
