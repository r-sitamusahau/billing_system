# System Diagrams — WASAC/REG Utility Billing v1.0.0

Each diagram lives in its own file under `docs/diagrams/` (source: `.mmd`, export: `.svg`).  
**Preview:** open `.svg` in browser, or paste `.mmd` into [mermaid.live](https://mermaid.live).

| # | Diagram | Source | SVG | Purpose |
|---|---------|--------|-----|---------|
| 1 | **ERD** | [01-erd.mmd](diagrams/01-erd.mmd) | [01-erd.svg](diagrams/01-erd.svg) | All 10 tables with FK relationships — no isolated entities |
| 2 | **System Architecture** | [02-system-architecture.mmd](diagrams/02-system-architecture.mmd) | [02-system-architecture.svg](diagrams/02-system-architecture.svg) | C4 context — actors, Spring Boot API, PostgreSQL, email |
| 3 | **High-Level Design (HLD)** | [03-high-level-design.mmd](diagrams/03-high-level-design.mmd) | [03-high-level-design.svg](diagrams/03-high-level-design.svg) | Spring Boot layers — security, controllers, services, JPA, DB routines |
| 4 | **Low-Level Design (LLD)** | [04-low-level-design-postpaid-bill.mmd](diagrams/04-low-level-design-postpaid-bill.mmd) | [04-low-level-design-postpaid-bill.svg](diagrams/04-low-level-design-postpaid-bill.svg) | Sequence diagram — reading → bill → trigger → approve → pay → SP |
| 5 | **Data Flow (DFD)** | [05-data-flow.mmd](diagrams/05-data-flow.mmd) | [05-data-flow.svg](diagrams/05-data-flow.svg) | WASAC postpaid + REG prepaid/postpaid pipelines, Task 6 routines |
| 6 | **User Flow** | [06-user-flow.mmd](diagrams/06-user-flow.mmd) | [06-user-flow.svg](diagrams/06-user-flow.svg) | Role workflows + exam demo path (Admin → Operator → Finance → Customer) |

---

## 1. Entity Relationship Diagram

**File:** `docs/diagrams/01-erd.mmd`

- 10 tables: `users`, `customers`, `meters`, `meter_readings`, `tariffs`, `tariff_tiers`, `bills`, `payments`, `notifications`, `prepaid_transactions`
- Every entity connects via at least one FK or logical pricing link
- `tariffs` ↔ `meters` via `meter_type`; `tariffs` ↔ `bills` via rates used at generation

---

## 2. System Architecture (C4 Context)

**File:** `docs/diagrams/02-system-architecture.mmd`

- Flowchart-style C4 context (actors, backend boundary, external systems) for reliable SVG preview
- Open `02-system-architecture.svg` in browser if VS Code preview fails

---

## 3. High-Level Design (Spring Boot Layers)

**File:** `docs/diagrams/03-high-level-design.mmd`

- Four layers: Presentation (10 controllers) → Security → Business (13 services + calculator) → Persistence (JPA + native SP calls)
- Cross-cutting: JWT filter, `@PreAuthorize`, async email, scheduler, MapStruct, Flyway V1–V7
- DB routines shown as first-class components: bill trigger, `mark_bill_paid`, `process_overdue_bills`

---

## 4. Low-Level Design — Postpaid Bill Sequence

**File:** `docs/diagrams/04-low-level-design-postpaid-bill.mmd`

- 7-phase sequence: setup → reading → generate (PENDING + trigger) → approve → customer view → payment (partial/full + SP) → overdue
- Includes exact Task 6 notification message format and dual messaging (DB + email)

---

## 5. Data Flow Diagram

**File:** `docs/diagrams/05-data-flow.mmd`

- Level-0 style DFD: inputs → processes P1–P10 → data stores → outputs
- WASAC water postpaid pipeline and REG prepaid/postpaid branches
- Task 6 routines (trigger, SP, cursor) as explicit data-flow nodes

---

## 6. User Flow by Role

**File:** `docs/diagrams/06-user-flow.mmd`

- Separate swimlanes per role with key API endpoints
- Convergence at notification delivery (in-app + email)
- Highlighted exam demo path: Admin → Operator → Finance → Customer

---

## ERD Relationship Summary

```
users ──────linked_user_id────── customers
users ──────captured_by──────── meter_readings
users ──────approved_by──────── bills
users ──────processed_by─────── payments, prepaid_transactions

customers ──customer_id──────── meters, bills, payments, notifications, prepaid_transactions
meters ─────meter_id─────────── meter_readings, bills, prepaid_transactions
meters ─────meter_type──────── tariffs (logical pricing lookup)

meter_readings ─meter_reading_id─ bills (1:1)
bills ────────bill_id────────── payments

tariffs ──────tariff_id──────── tariff_tiers
tariffs ──────rates_used─────── bills (logical, at generation time)
```
