# WASAC/REG Utility Billing System

**Version:** 1.0.0  
**Stack:** Java 17 · Spring Boot 3.2.12 · PostgreSQL · JWT · Flyway · MapStruct

A secure, automated utility billing backend for Water and Sanitation Corporation (WASAC) and Rwanda Energy Group (REG). Supports **postpaid** billing (water today; electricity transition target) and **prepaid** electricity (current REG model). Manages customers, meters, readings, tariffs, bills, payments, and notifications.

---

## Prerequisites

| Tool | Version |
|------|---------|
| Java JDK | 17+ |
| Maven | 3.8+ |
| PostgreSQL | 14+ |

---

## Database Setup

```sql
CREATE DATABASE utility_billing_db;
```

Flyway migrations run automatically on startup (`V1__init_schema.sql`, `V2__triggers_and_procedures.sql`, `V3__seed_data.sql`).

---

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_USERNAME` | `postgres` | PostgreSQL username |
| `DB_PASSWORD` | `postgres` | PostgreSQL password |
| `JWT_SECRET` | (see application.yml) | JWT signing key (min 256 bits) |
| `MAIL_USERNAME` | `your-email@gmail.com` | Gmail SMTP username |
| `MAIL_PASSWORD` | `your-app-password` | Gmail app password |

---

## Running the Application

```bash
# Development profile (default)
mvn spring-boot:run

# Production profile
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

**Swagger UI:** http://localhost:8080/swagger-ui/index.html  
**API Docs:** http://localhost:8080/v3/api-docs

---

## Default Admin Credentials

| Field | Value |
|-------|-------|
| Email | `sitamusahauruth@gmail.com` |
| Password | `Admin@12345` |
| Role | `ROLE_ADMIN` |

Seeded idempotently on first startup via `DataSeeder`. Only one admin exists — admins **cannot** create other admin accounts.

---

## Demo Seed Data (auto on first startup)

`DemoDataSeeder` creates staff, 4 customers with **water POSTPAID meters**, readings, and an **approved bill for Fred Gisa**.

**Fred Gisa = full E2E test** (notifications, emails → real Gmail). Others use fake `@fake.wasac` emails.

| Role | ID | Login email | Password |
|------|-----|-------------|----------|
| Admin | `000` | `sitamusahauruth@gmail.com` | `Admin@12345` |
| Operator | `001` | `operator@wasac.rw` | `Operator@123` |
| Finance | `002` | `finance@wasac.rw` | `Finance@123` |
| **Fred Gisa (CUSTOMER)** | `003` | `fred.gisa@wasac.rw` | `Customer@123` |
| Alice (CUSTOMER) | `004` | `alice@fake.wasac` | `Customer@123` |
| Bob (CUSTOMER) | `005` | `bob@fake.wasac` | `Customer@123` |
| Claire (CUSTOMER) | `006` | `claire@fake.wasac` | `Customer@123` |

| Entity | Fred Gisa IDs | Notes |
|--------|---------------|-------|
| Customer profile | `002` | National ID `1199887766554433` |
| Bill email / notifications | `sitamusahauruth@gmail.com` | Real inbox for emails |
| Water meter | `002` | `WTR-KGL-FRED-001` |
| Meter reading | `001` | Jan 2024, 150 units |
| Bill | `001` | `BILL-FRED-JAN-2024`, status **APPROVED**, total **64,310 FRW** |

**Other customers:** customer `001` Alice, `003` Bob, `004` Claire — meters `001`,`003`,`004` — readings seeded, no bills (test other tasks separately).

To re-seed demo data: delete user `fred.gisa@wasac.rw` from DB and restart, or use a fresh database.

---

## User Account Flows

### Staff accounts (Operator, Finance, Customer) — created by Admin

```
Admin POST /api/v1/users  →  sets password in request body
        ↓
System saves BCrypt-hashed password
        ↓
System emails credentials to the user (email, password, role)
        ↓
User POST /api/v1/auth/login  →  receives JWT
```

Email subject: **Your Utility Billing System Account**

### Customer self-registration

`POST /api/v1/auth/register` is for **customer self-registration only** (always `ROLE_CUSTOMER`). Requires a unique **national ID** and **address**, plus password (not emailed). Staff roles must be created by an admin.

---

## Billing Models

| Model | Meter setting | How it works |
|-------|---------------|--------------|
| **Postpaid** | `billingModel: POSTPAID` | Operator captures reading → Finance generates monthly bill → approve → pay |
| **Prepaid** | `billingModel: PREPAID` | Finance tops up balance → consumption auto-deducted on each reading (no monthly bill) |

Water is postpaid today. Electricity can be postpaid (REG transition goal) or prepaid (current token model).

## Postpaid Billing

### Bill calculation (`POST /api/v1/bills/generate`)

| Step | Formula |
|------|---------|
| Consumption | `current reading − previous reading` (units) |
| Base amount | `consumption × unit price` |
| Fixed charge | From active tariff |
| VAT | `(base + fixed) × VAT%` |
| Penalty | `(base + fixed + VAT) × penalty%` **only if a prior bill on the same meter is still unpaid** |
| Total | `base + fixed + VAT + penalty` |
| Due date | Today + 30 days |
| Status | `PENDING` |

### Status lifecycle

```
PENDING → APPROVED → PAID
            ↓
         OVERDUE (due date passed, still unpaid)
```

| Status | Set by |
|--------|--------|
| `PENDING` | System on bill generation |
| `APPROVED` | Finance — `PATCH /bills/{id}/approve` |
| `PAID` | Stored procedure `mark_bill_paid` when balance = 0 |
| `OVERDUE` | Admin endpoint or daily scheduled job + DB procedure |

### Partial payments

Payments are only accepted on **APPROVED** or **OVERDUE** bills. Each payment is a separate row. The bill keeps `amountPaid` and `outstandingBalance` until balance reaches **exactly zero**, then status becomes `PAID`.

Example: Bill 37,170 FRW → pay 20,000 (still APPROVED, outstanding 17,170) → pay 17,170 (PAID).

### End-to-end flow

1. **Admin** — `POST /customers`, `POST /meters` (POSTPAID)
2. **Operator** — `POST /readings`
3. **Finance** — `POST /bills/generate` → DB trigger inserts notification + email sent
4. **Finance** — `PATCH /bills/{id}/approve`
5. **Customer** views bill — `GET /bills/customer/{id}`
6. **Finance** — `POST /payments` (partial or full)
7. On full payment — `mark_bill_paid` procedure + payment notification + email

---

## API Endpoints

### Authentication (`/api/v1/auth`) — Public

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/register` | Customer self-registration (`ROLE_CUSTOMER` only) |
| POST | `/login` | Login, returns JWT |

### Users (`/api/v1/users`) — ROLE_ADMIN

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/` | Create user (password required; credentials emailed) |
| GET | `/` | List users (paginated) |
| GET | `/{id}` | Get user |
| PUT | `/{id}` | Update user |
| DELETE | `/{id}` | Soft delete |
| PATCH | `/{id}/activate` | Activate |
| PATCH | `/{id}/deactivate` | Deactivate |
| GET | `/search?q=` | Search by name/email |

### Customers (`/api/v1/customers`) — ROLE_ADMIN, ROLE_OPERATOR

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/` | Create customer |
| GET | `/` | List customers |
| GET | `/{id}` | Get customer |
| PUT | `/{id}` | Update customer |
| DELETE | `/{id}` | Soft delete |
| GET | `/search?q=` | Search |
| GET | `/{id}/meters` | Customer meters |
| GET | `/{id}/bills` | Customer bills |

### Meters (`/api/v1/meters`) — ROLE_ADMIN, ROLE_OPERATOR

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/` | Create meter |
| GET | `/` | List meters |
| GET | `/{id}` | Get meter |
| PUT | `/{id}` | Update meter |
| DELETE | `/{id}` | Delete meter |
| GET | `/search?q=` | Search by meter number |
| PATCH | `/{id}/activate` | Activate |
| PATCH | `/{id}/deactivate` | Deactivate |

### Meter Readings (`/api/v1/readings`) — ROLE_OPERATOR

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/` | Capture reading |
| GET | `/` | List readings |
| GET | `/{id}` | Get reading |
| GET | `/meter/{meterId}` | Readings by meter |
| PUT | `/{id}` | Update reading |
| DELETE | `/{id}` | Delete reading |

### Tariffs (`/api/v1/tariffs`) — ROLE_ADMIN

Tariffs are **versioned**. `PUT /{id}` does not edit rates in place — it retires the old tariff and creates a **new version** with a **future** `effectiveFrom` date (applies only to future billing cycles).

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/` | Create tariff (new version) |
| GET | `/` | List tariffs |
| GET | `/{id}` | Get tariff |
| PUT | `/{id}` | Publish new tariff version (future `effectiveFrom` required) |
| DELETE | `/{id}` | Deactivate tariff |
| POST | `/{id}/tiers` | Add tier |
| GET | `/{id}/tiers` | Get tiers |
| DELETE | `/tiers/{tierId}` | Delete tier |

### Bills (`/api/v1/bills`) — ROLE_ADMIN, ROLE_FINANCE, ROLE_CUSTOMER

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/generate` | Generate bill (ADMIN, FINANCE) |
| GET | `/` | List bills (filterable) |
| GET | `/{id}` | Get bill |
| GET | `/customer/{customerId}` | Bills by customer |
| PATCH | `/{id}/approve` | Approve bill |
| PATCH | `/{id}/mark-overdue` | Mark overdue |
| POST | `/process-overdue` | Run overdue stored procedure |

### Payments (`/api/v1/payments`) — ROLE_ADMIN, ROLE_FINANCE

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/` | Record payment |
| GET | `/` | List payments |
| GET | `/{id}` | Get payment |
| GET | `/bill/{billId}` | Payments by bill |
| GET | `/customer/{customerId}` | Payment history |

### Prepaid (`/api/v1/prepaid`) — PREPAID meters only

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/topup` | Top up prepaid balance (ADMIN, FINANCE) |
| GET | `/balance/{meterId}` | Check prepaid balance |
| GET | `/my-transactions` | Customer transaction history (CUSTOMER) |
| GET | `/meter/{meterId}/transactions` | Transactions for a meter |

### Notifications (`/api/v1/notifications`) — ROLE_CUSTOMER, ROLE_ADMIN

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/` | List notifications |
| PATCH | `/{id}/read` | Mark as read |
| GET | `/unread-count` | Unread count |

---

## Authentication

All endpoints except `/api/v1/auth/**` and Swagger require a Bearer JWT:

```
Authorization: Bearer <token>
```

---

## Project Structure

```
com.utility.billing
├── config/          # Security, JWT, Swagger, Mail, CORS, Audit
├── controller/      # REST controllers
├── dto/             # Request & Response DTOs
├── entity/          # JPA entities
├── enums/           # Domain enums
├── exception/       # Custom exceptions + global handler
├── mapper/          # MapStruct mappers
├── repository/      # JPA repositories
├── security/        # JWT filter, UserDetailsService
├── service/         # Service interfaces
│   └── impl/        # Service implementations
└── util/            # Utilities
```

---

## Database Routines

1. **Trigger** `trg_bill_generated_notification` — inserts notification on bill insert
2. **Procedure** `mark_bill_paid(bill_id)` — marks bill PAID, inserts payment notification
3. **Procedure** `process_overdue_bills()` — cursor-based overdue bill processing

## Diagrams

| Diagram | File |
|---------|------|
| ERD (all tables linked) | `docs/diagrams/01-erd.mmd` |
| System Architecture | `docs/diagrams/02-system-architecture.mmd` |
| High-Level Design | `docs/diagrams/03-high-level-design.mmd` |
| Low-Level Design (postpaid) | `docs/diagrams/04-low-level-design-postpaid-bill.mmd` |
| Data Flow | `docs/diagrams/05-data-flow.mmd` |
| User Flow | `docs/diagrams/06-user-flow.mmd` |

See `docs/DIAGRAMS.md` for the full index. Preview at [mermaid.live](https://mermaid.live).

---

## License

Academic project — WASAC/REG Utility Billing System Exam Paper.
