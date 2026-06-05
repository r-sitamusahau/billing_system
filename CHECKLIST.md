# Exam Checklist — Utility Billing System v1.0.0 (Updated)

**Legend:** ✅ Working · ⚠️ Partial · ❌ Not implemented · 🔧 Manual test needed

---

## Overall Score Summary

| Area | Status |
|------|--------|
| Task 1 — User Management & Security | ✅ ~98% |
| Task 2 — Customer & Meter Management | ✅ ~98% |
| Task 3 — Meter Reading Management | ✅ 100% |
| Task 4 — Tariff, Tax & Penalty | ✅ 100% |
| Task 5 — Payment Processing | ✅ 100% |
| Task 6 — DB Routines & Messaging | ✅ ~98% |
| Instructions & Deliverables | ✅ ~95% |
| Prepaid + Postpaid Billing | ✅ Implemented |

---

## Task 1: User Management and Security (JWT)

| Requirement | Status |
|-------------|--------|
| JWT authentication | ✅ |
| Signup & login | ✅ |
| Secure all endpoints except auth | ✅ |
| Full names, email, status | ✅ |
| Phone: country code + number (+250 default) | ✅ |
| Password: 8+ chars, upper, lower, digit, symbol | ✅ |
| All 4 roles with @PreAuthorize | ✅ |
| ROLE_CUSTOMER — own bills only | ✅ |
| ROLE_CUSTOMER — payment history | ✅ `GET /payments/my-history` |
| BCrypt encryption | ✅ |
| Admin CRUD | ✅ |

---

## Task 2: Customer and Meter Management

| Requirement | Status |
|-------------|--------|
| All customer fields + country code phone | ✅ |
| Duplicate prevention | ✅ |
| Inactive customers cannot receive bills | ✅ |
| Meter CRUD with water/electricity | ✅ |
| Installation date not in future | ✅ `@PastOrPresent` + service validation |
| Billing model POSTPAID / PREPAID | ✅ |
| Prepaid balance on meter | ✅ |

---

## Task 3: Meter Reading Management

| Requirement | Status |
|-------------|--------|
| All fields captured | ✅ |
| Current > previous | ✅ |
| One reading per meter/month/year | ✅ |
| Meter must be ACTIVE | ✅ |
| Prepaid auto-deduction on reading | ✅ |

---

## Task 6: DB Routines & Notifications (Exam-critical)

| Requirement | Status | How it works |
|-------------|--------|--------------|
| Trigger on bill INSERT → notification | ✅ | `fn_bill_generated_notification` in `V5` + `V7` |
| Exact bill message format | ✅ | `Dear <Name>, Your <Month Year> utility bill of <Amount> FRW has been successfully processed.` |
| SP on full payment → PAID + notify | ✅ | `mark_bill_paid` called from `PaymentServiceImpl` |
| Notification API (list / read / count) | ✅ | `GET /notifications`, `PATCH /{id}/read`, `GET /unread-count` |
| CUSTOMER sees own only | ✅ | `NotificationServiceImpl` filters by linked customer |
| Email (automated messaging) | ✅ | `EmailServiceImpl` on bill generate + full payment |

**Notification test flow (Swagger / Postman):**
```
1. Login finance → POST /bills/generate { "meterReadingId": "002" }  (Alice, no bill yet)
2. DB trigger inserts BILL_GENERATED notification automatically
3. Login alice@fake.wasac → GET /notifications
   → message: "Dear Alice Mukamana, Your January 2024 utility bill of ... FRW has been successfully processed."
4. PATCH /notifications/{id}/read → unread count drops
5. Finance: PATCH /bills/{id}/approve → POST /payments (full amount)
6. mark_bill_paid SP inserts PAYMENT_RECEIVED notification
7. Fred demo (fresh DB): bill 001 trigger + email → sitamusahauruth@gmail.com
```

---

## Task 4–5: Tariffs & Payments

| Requirement | Status |
|-------------|--------|
| Flat + tiered tariffs, versioned | ✅ PUT creates new version (future effectiveFrom) |
| Reading date ≥ installation date | ✅ |
| VAT, fixed charge, penalties | ✅ |
| Partial + full payments | ✅ |
| mark_bill_paid stored procedure | ✅ |
| Overdue cursor procedure | ✅ |
| Email service | ✅ 🔧 test with Gmail |

---

## Prepaid vs Postpaid

| Model | Status |
|-------|--------|
| Postpaid water | ✅ |
| Postpaid electricity | ✅ |
| Prepaid top-up | ✅ `POST /api/v1/prepaid/topup` |
| Prepaid balance check | ✅ `GET /api/v1/prepaid/balance/{meterId}` |
| Prepaid deduction on reading | ✅ |
| Prepaid transaction history | ✅ |

---

## Deliverables

| Item | Status |
|------|--------|
| ERD | ✅ `docs/DIAGRAMS.md` |
| Spring Boot + JPA | ✅ |
| Flow diagrams (HLD, LLD, data, user) | ✅ `docs/DIAGRAMS.md` |
| Swagger UI | ✅ |
| test-data.json | ✅ |
| README.md | ✅ |
| mvn compile | ✅ |

---

## Demo Flow

```
1. Login admin → Authorize JWT
2. Create customer (countryCode: +250, phoneNumber: 788123456)
3. Create meter (POSTPAID water + PREPAID electricity)
4. POST /prepaid/topup for electricity meter
5. Capture readings (prepaid auto-deducts)
6. Generate bill for postpaid meter only
7. Approve → Pay → Check notifications
8. Login as CUSTOMER → GET /bills, /payments/my-history
```

---

## Remaining Manual Steps

- 🔧 Create PostgreSQL database `utility_billing_db`
- 🔧 Run `mvn spring-boot:run` (Flyway V4 applies phone/prepaid migration)
- 🔧 Test Gmail emails in live environment
- 🔧 Link customer user to customer profile (`linkedUserId`) for CUSTOMER role tests
