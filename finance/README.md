# Finance Data Processing and Access Control Backend

A REST API for a finance dashboard system built with **Spring Boot 3**, **MySQL**, and **JWT authentication**. The system manages financial records, enforces role-based access control across three user tiers, and exposes analytics endpoints for a frontend dashboard.

---

## Table of Contents

- [Tech Stack](#tech-stack)
- [Prerequisites](#prerequisites)
- [Getting Started](#getting-started)
- [Default Credentials](#default-credentials)
- [Role Permission Matrix](#role-permission-matrix)
- [API Reference](#api-reference)
- [Error Handling](#error-handling)
- [Data Models](#data-models)
- [Running the Test Suite](#running-the-test-suite)
- [Troubleshooting](#troubleshooting)
- [Design Decisions & Assumptions](#design-decisions--assumptions)
- [Architecture](#architecture)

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

## Prerequisites

Before you start, make sure you have all of these installed:

| Tool | Version | Download |
|---|---|---|
| Java JDK | 17 or higher | https://adoptium.net |
| Maven | 3.8 or higher | https://maven.apache.org/download.cgi |
| MySQL | 8.0 or higher | https://dev.mysql.com/downloads/mysql |
| Postman | Any recent version | https://www.postman.com/downloads |

Verify your installations before continuing:
```bash
java -version    # must show 17.x.x or higher
mvn -version     # must show 3.8.x or higher
mysql --version  # must show 8.x.x
```

---

## Getting Started

Follow every step in order. Do not skip any step.

### Step 1 — Create the MySQL database

Open MySQL Workbench, MySQL Shell, or the MySQL command line and run:

```sql
CREATE DATABASE finance_db;
```

You only need to do this once.

### Step 2 — Create application.properties

The repository includes `application.properties.example` as a safe template (no real credentials). You must create the actual config file from it:

**Mac / Linux:**
```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

**Windows:**
```cmd
copy src\main\resources\application.properties.example src\main\resources\application.properties
```

Now open `src/main/resources/application.properties` in any text editor and fill in your values:

```properties
# Application Name
spring.application.name=finance-backend

# MySQL — set username and password to match your local MySQL installation
spring.datasource.url=jdbc:mysql://localhost:3306/finance_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD_HERE
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA / Hibernate
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL8Dialect

# JWT — required, do not leave blank
# The secret must be a Base64-encoded string that decodes to at least 32 characters (256 bits).
# The value below is pre-validated and ready to use. Only replace it if you know what you are doing.
app.jwt.secret=bXlTZWNyZXRLZXkxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkw
app.jwt.expiration=86400000

# Server port
server.port=8080
```

> **JWT secret requirement:** The `app.jwt.secret` value must be a Base64-encoded key that decodes to at least 32 characters. If you use a key that is too short, the application will fail to start with a "key not secure enough" error. The default value provided above already meets this requirement — do not shorten it.

### Step 3 — Build the project

From inside the `finance/` folder (where `pom.xml` is located), run:

```bash
mvn clean package -DskipTests
```

This compiles all source files and creates a runnable `.jar` in the `target/` folder. The first run takes 1–3 minutes as Maven downloads dependencies.

### Step 4 — Start the server

```bash
java -jar target/finance-0.0.1-SNAPSHOT.jar
```

Watch the console output. The server is ready when you see a line like:
```
Started FinanceApplication in 4.123 seconds
```

**What happens automatically on first startup:**
- Hibernate creates all database tables
- Three roles are inserted: `ADMIN`, `ANALYST`, `VIEWER`
- One default admin account is created — **but only if the `users` table is completely empty**

> If you have run the app before and the `users` table already has rows, the default admin will **not** be recreated. See [Troubleshooting](#troubleshooting) → "Login returns 401" if this happens.

### Step 5 — Verify

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

A successful response looks like:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "id": 1,
  "username": "admin",
  "roles": ["ROLE_ADMIN"]
}
```

If you see a token, everything is working.

---

## Default Credentials

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | ADMIN |

This account is created automatically on the very first startup. Use it to log in and then create other users (VIEWER or ANALYST) via the API.

> Change this password before exposing the API to any network other than your own machine.

---

## Role Permission Matrix

| Endpoint | VIEWER | ANALYST | ADMIN |
|---|:---:|:---:|:---:|
| `POST /api/auth/login` | ✅ | ✅ | ✅ |
| `GET /api/dashboard/summary` | ✅ | ✅ | ✅ |
| `GET /api/dashboard/category-wise` | ✅ | ✅ | ✅ |
| `GET /api/dashboard/trends` | ✅ | ✅ | ✅ |
| `GET /api/dashboard/recent` | ✅ | ✅ | ✅ |
| `GET /api/finance` (list) | ❌ 403 | ✅ | ✅ |
| `GET /api/finance/{id}` | ❌ 403 | ✅ | ✅ |
| `GET /api/finance/search` | ❌ 403 | ✅ | ✅ |
| `POST /api/finance/create` | ❌ 403 | ❌ 403 | ✅ |
| `PUT /api/finance/update/{id}` | ❌ 403 | ❌ 403 | ✅ |
| `DELETE /api/finance/delete/{id}` | ❌ 403 | ❌ 403 | ✅ |
| `GET /api/finance/deleted` | ❌ 403 | ❌ 403 | ✅ |
| `POST /api/finance/restore/{id}` | ❌ 403 | ❌ 403 | ✅ |
| `GET /api/users` | ❌ 403 | ❌ 403 | ✅ |
| `POST /api/users` | ❌ 403 | ❌ 403 | ✅ |
| `PUT /api/users/{id}` | ❌ 403 | ❌ 403 | ✅ |
| `DELETE /api/users/{id}` | ❌ 403 | ❌ 403 | ✅ |

Requests with no token or an invalid token return `401 Unauthorized`.

---

## API Reference

All protected endpoints require:
```
Authorization: Bearer <token>
```

Get a token by calling `POST /api/auth/login` first.

---

### Authentication

#### `POST /api/auth/login` — Public, no token required

Request:
```json
{
  "username": "admin",
  "password": "admin123"
}
```

Response `200 OK`:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "id": 1,
  "username": "admin",
  "email": "admin@finance.com",
  "roles": ["ROLE_ADMIN"]
}
```

Errors: `400` missing fields, `401` wrong credentials or inactive account.

---

### User Management — ADMIN only

#### `POST /api/users` — Create a user

```json
{
  "username": "john_analyst",
  "email": "john@company.com",
  "password": "secure123",
  "roles": ["ANALYST"]
}
```

Valid roles: `VIEWER`, `ANALYST`, `ADMIN`

Validation:
- `username`: 3–20 characters, letters/numbers/underscores only
- `email`: valid format, must be unique
- `password`: minimum 6 characters
- `roles`: at least one required

Response `201 Created`.

#### `GET /api/users?page=0&size=10` — List users (paginated)

#### `GET /api/users/{id}` — Get one user. Returns `404` if not found.

#### `PUT /api/users/{id}` — Update user. All fields optional.

```json
{ "status": "INACTIVE" }
```

Valid status values: `ACTIVE`, `INACTIVE`

#### `DELETE /api/users/{id}` — Delete a user

Two safety guards apply:
1. Cannot delete the last remaining ADMIN — returns `400`
2. An admin cannot delete their own account — returns `400`

---

### Finance Records

#### `POST /api/finance/create` — ADMIN only

```json
{
  "amount": 5000.00,
  "type": "INCOME",
  "category": "Salary",
  "transactionDate": "2024-01-15",
  "description": "Monthly salary"
}
```

Valid types: `INCOME`, `EXPENSE`. `description` is optional.

Response `201 Created`.

#### `GET /api/finance?page=0&size=10` — ANALYST + ADMIN

Paginated list of all active (non-deleted) records.

#### `GET /api/finance/{id}` — ANALYST + ADMIN

Single record. Returns `404` if not found or soft-deleted.

#### `PUT /api/finance/update/{id}` — ADMIN only

Same body as create. Returns `404` if record not found.

---

### Search & Filter — ANALYST + ADMIN

#### `GET /api/finance/search`

All parameters are optional and fully combinable:

| Parameter | Type | Example |
|---|---|---|
| `type` | `INCOME` or `EXPENSE` | `?type=INCOME` |
| `category` | string | `?category=Food` |
| `startDate` | `YYYY-MM-DD` | `?startDate=2024-01-01` |
| `endDate` | `YYYY-MM-DD` | `?endDate=2024-01-31` |
| `searchText` | string | `?searchText=salary` |
| `page` | int, 0-based, default `0` | `?page=0` |
| `size` | int, default `10` | `?size=20` |

Example combined request:
```
GET /api/finance/search?type=EXPENSE&startDate=2024-01-01&endDate=2024-01-31
```

`endDate` must not be before `startDate` — returns `400`.

---

### Soft Delete & Restore — ADMIN only

Finance records are never permanently erased. Deleting sets an `is_deleted` flag; the record disappears from normal queries but can be restored.

| Endpoint | Description |
|---|---|
| `DELETE /api/finance/delete/{id}` | Soft-delete a record |
| `GET /api/finance/deleted` | List all soft-deleted records |
| `POST /api/finance/restore/{id}` | Restore a deleted record |

---

### Dashboard Analytics — All roles

| Endpoint | Description |
|---|---|
| `GET /api/dashboard/summary` | Total income, expense, net balance, category totals, record count |
| `GET /api/dashboard/category-wise` | Amounts grouped by category |
| `GET /api/dashboard/trends` | Monthly income/expense breakdown |
| `GET /api/dashboard/recent?limit=5` | Most recent N records (default 5) |

Example `/summary` response:
```json
{
  "totalIncome": 15000.00,
  "totalExpense": 4200.00,
  "netBalance": 10800.00,
  "categoryWiseTotals": {
    "Salary": 10000.00,
    "Food": 1200.00
  },
  "totalRecords": 12
}
```

---

## Error Handling

All errors return a consistent JSON shape:

```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Username is already taken!",
  "path": "/api/users"
}
```

For validation failures, a `details` map lists each field error:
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

| Status | When |
|---|---|
| `400` | Validation failure, duplicate value, business rule violation |
| `401` | No/invalid/expired JWT, wrong credentials, inactive account |
| `403` | Authenticated but wrong role |
| `404` | Resource not found |
| `500` | Unexpected server error |

---

## Data Models

### User

| Field | Type | Rules |
|---|---|---|
| `username` | String | Unique, 3–20 chars, alphanumeric + underscore |
| `email` | String | Unique, valid email format |
| `password` | String | Min 6 chars — stored BCrypt hashed, never returned |
| `roles` | Set | One or more of `VIEWER`, `ANALYST`, `ADMIN` |
| `status` | Enum | `ACTIVE` or `INACTIVE` |

### FinanceRecord

| Field | Type | Rules |
|---|---|---|
| `amount` | BigDecimal | Required, must be > 0 |
| `type` | Enum | `INCOME` or `EXPENSE` |
| `category` | String | Required, non-blank |
| `transactionDate` | LocalDate | Required, format `YYYY-MM-DD` |
| `description` | String | Optional |

### JWT Token

- Algorithm: HMAC-SHA256
- Expiry: 24 hours (configurable via `app.jwt.expiration` in milliseconds)
- Secret must be Base64-encoded and decode to at least 32 characters (256 bits)

---

## Running the Test Suite

The `postman/` folder contains a collection with **53 requests and 93 test assertions**.

### What is tested

- Login: valid, wrong password, inactive account, missing token
- Full user lifecycle: create, read, update, deactivate, reactivate, delete
- Finance record CRUD with validation edge cases
- Search and filter with combined parameters
- Soft delete and restore
- Dashboard analytics
- Role-based access for all three roles

### How to run

1. Make sure the server is running
2. Open Postman → **Import** → select `postman/Finance_API_Tests.postman_collection.json`
3. Open the collection → click the three dots (…) → **Edit** → **Variables** tab
4. Set `baseUrl` to `http://localhost:8080` and save
5. Click **Run collection** (the play button at the top of the collection sidebar)
6. In the Collection Runner, click **Run Finance...**

All 93 assertions should pass on a clean database.

### Reset to clean state before re-running

The tests create users and finance records. Running the tests a second time without resetting will cause failures (duplicate usernames, leftover data). Before each run on a persistent database, reset like this:

```sql
USE finance_db;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE audit_logs;
TRUNCATE TABLE finance_records;
TRUNCATE TABLE user_roles;
TRUNCATE TABLE users;
TRUNCATE TABLE roles;
SET FOREIGN_KEY_CHECKS = 1;
```

Then **restart the server**. `DataInitializer` will re-seed the roles and admin account on startup.

### Swagger UI

Live API documentation while the server is running:
```
http://localhost:8080/swagger-ui/index.html
```

---

## Troubleshooting

### ❌ "Failed to configure a DataSource" on startup

Your `application.properties` file is missing or has wrong database settings.

Fix:
1. Confirm you created `application.properties` from the `.example` file (Step 2 above)
2. Confirm MySQL is running
3. Double-check `spring.datasource.username` and `spring.datasource.password`

---

### ❌ "key not secure enough" error on startup

Your `app.jwt.secret` is too short. The HMAC-SHA256 algorithm requires the key to decode to at least 32 characters.

Fix: Make sure `application.properties` contains exactly:
```properties
app.jwt.secret=bXlTZWNyZXRLZXkxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkw
```
This value is already valid. If you changed it to something shorter, restore it.

---

### ❌ Port 8080 already in use

Something else is running on port 8080.

Fix: Change the port in `application.properties`:
```properties
server.port=9090
```
Then update `baseUrl` in Postman to `http://localhost:9090`.

---

### ❌ Login returns 401 with `admin` / `admin123`

The default admin was not created because the `users` table was not empty when the server started. `DataInitializer` only creates the admin if **no users exist at all**.

Fix — reset the database and restart:
```sql
USE finance_db;
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE audit_logs;
TRUNCATE TABLE finance_records;
TRUNCATE TABLE user_roles;
TRUNCATE TABLE users;
TRUNCATE TABLE roles;
SET FOREIGN_KEY_CHECKS = 1;
```
Then restart the server. The admin account will be created on startup.

---

### ❌ 403 Forbidden on an endpoint you expect to access

Your token belongs to a user whose role does not have permission for that endpoint. Check the [Role Permission Matrix](#role-permission-matrix).

Also check that you are sending the token correctly — there must be a space between `Bearer` and the token:
```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

---

### ❌ Postman tests fail on a second run (duplicate username, 500 errors)

Data from the previous run is still in the database. See [Reset to clean state](#reset-to-clean-state-before-re-running) above.

---

### ❌ 500 Internal Server Error on startup

Check the full stack trace printed to the console. Common causes:
- MySQL is not running
- Wrong database credentials in `application.properties`
- `app.jwt.secret` is missing from `application.properties` entirely

---

## Design Decisions & Assumptions

**Admin-only record creation.** The assignment defines Admin as the role that can "create, update, and manage records." Analysts are read-only on finance records — they can view and search but not write. Enforced at both URL-security level and `@PreAuthorize` on each method (defence in depth).

**Soft delete over hard delete.** Finance records are soft-deleted via an `is_deleted` flag, not permanently removed. This preserves the audit trail, which is critical in any financial system. Hibernate's `@SQLDelete` and `@Where` annotations automatically exclude deleted records from all normal queries.

**Dashboard open to all roles.** VIEWER exists to give read-only access to the dashboard. This lets non-technical stakeholders (executives, auditors) see financial summaries without access to raw transaction data.

**No self-registration.** User accounts are provisioned by an Admin only. Public sign-up is intentionally absent — in a company finance system, uncontrolled registration is a security risk.

**Global dashboard totals.** Dashboard aggregations cover all records in the system, not filtered by the current user. This reflects a company-finance model where records belong to the organisation.

**Audit logging beyond requirements.** Every create, update, delete, and restore action is recorded in `audit_logs` with the acting user and timestamp. Not required by the assignment but standard practice in financial systems.

**Stateless JWT.** No server-side sessions. JWT tokens carry all identity information, making the backend horizontally scalable.

**MySQL dialect.** The monthly trends query uses MySQL-specific `YEAR()` and `MONTH()` functions. Switching to a different database would require updating this query. Everything else uses portable JPQL.

---

## Architecture

```
finance/src/main/java/com/vignesh/finance/
├── config/
│   ├── DataInitializer.java         # Seeds roles + default admin on first startup
│   ├── JwtAuthenticationFilter.java # Validates JWT on every incoming request
│   └── SecurityConfig.java          # URL-level access rules + exception entry points
├── controller/                      # HTTP only — delegates to services
├── service/                         # All business logic lives here
│   └── AuditLogService.java         # Writes audit_logs on every data mutation
├── repository/                      # Spring Data JPA — database access only
├── entity/                          # JPA entities (User, Role, FinanceRecord, AuditLog)
├── dto/request|response/            # API input/output shapes — entities never exposed directly
├── enums/                           # RoleType, UserStatus, TransactionType
├── exception/                       # Custom exceptions + GlobalExceptionHandler
└── security/                        # JwtUtils, UserDetailsImpl, UserDetailsServiceImpl
```

Strict **Controller → Service → Repository** layering. Business logic only in services. Controllers handle HTTP only. Repositories handle database only.
