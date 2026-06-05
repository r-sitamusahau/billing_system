-- Migrate from UUID to simple memorable IDs: 000, 001, 002, ...

-- Drop existing objects
DROP TRIGGER IF EXISTS trg_bill_generated_notification ON bills;
DROP FUNCTION IF EXISTS fn_bill_generated_notification();
DROP PROCEDURE IF EXISTS mark_bill_paid(UUID);
DROP PROCEDURE IF EXISTS mark_bill_paid(VARCHAR);
DROP PROCEDURE IF EXISTS process_overdue_bills();

DROP TABLE IF EXISTS prepaid_transactions CASCADE;
DROP TABLE IF EXISTS notifications CASCADE;
DROP TABLE IF EXISTS payments CASCADE;
DROP TABLE IF EXISTS bills CASCADE;
DROP TABLE IF EXISTS tariff_tiers CASCADE;
DROP TABLE IF EXISTS tariffs CASCADE;
DROP TABLE IF EXISTS meter_readings CASCADE;
DROP TABLE IF EXISTS meters CASCADE;
DROP TABLE IF EXISTS customers CASCADE;
DROP TABLE IF EXISTS users CASCADE;

DROP SEQUENCE IF EXISTS user_id_seq;
DROP SEQUENCE IF EXISTS customer_id_seq;
DROP SEQUENCE IF EXISTS meter_id_seq;
DROP SEQUENCE IF EXISTS reading_id_seq;
DROP SEQUENCE IF EXISTS tariff_id_seq;
DROP SEQUENCE IF EXISTS tier_id_seq;
DROP SEQUENCE IF EXISTS bill_id_seq;
DROP SEQUENCE IF EXISTS payment_id_seq;
DROP SEQUENCE IF EXISTS notification_id_seq;
DROP SEQUENCE IF EXISTS prepaid_tx_id_seq;

-- ID sequences (000, 001, 002...)
CREATE SEQUENCE user_id_seq START 0 MINVALUE 0;
CREATE SEQUENCE customer_id_seq START 0 MINVALUE 0;
CREATE SEQUENCE meter_id_seq START 0 MINVALUE 0;
CREATE SEQUENCE reading_id_seq START 0 MINVALUE 0;
CREATE SEQUENCE tariff_id_seq START 0 MINVALUE 0;
CREATE SEQUENCE tier_id_seq START 0 MINVALUE 0;
CREATE SEQUENCE bill_id_seq START 0 MINVALUE 0;
CREATE SEQUENCE payment_id_seq START 0 MINVALUE 0;
CREATE SEQUENCE notification_id_seq START 0 MINVALUE 0;
CREATE SEQUENCE prepaid_tx_id_seq START 0 MINVALUE 0;

CREATE TABLE users (
    id              VARCHAR(10) PRIMARY KEY,
    full_name       VARCHAR(255) NOT NULL,
    email           VARCHAR(255) NOT NULL UNIQUE,
    country_code    VARCHAR(10)  NOT NULL DEFAULT '+250',
    phone_number    VARCHAR(50)  NOT NULL,
    password        VARCHAR(255) NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    role            VARCHAR(30)  NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(255),
    updated_by      VARCHAR(255)
);

CREATE TABLE customers (
    id              VARCHAR(10) PRIMARY KEY,
    full_name       VARCHAR(255) NOT NULL,
    national_id     VARCHAR(50)  NOT NULL UNIQUE,
    email           VARCHAR(255) NOT NULL,
    country_code    VARCHAR(10)  NOT NULL DEFAULT '+250',
    phone_number    VARCHAR(50)  NOT NULL,
    address         TEXT         NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    linked_user_id  VARCHAR(10)  REFERENCES users(id),
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(255),
    updated_by      VARCHAR(255)
);

CREATE TABLE meters (
    id                  VARCHAR(10) PRIMARY KEY,
    meter_number        VARCHAR(100) NOT NULL UNIQUE,
    meter_type          VARCHAR(20)  NOT NULL,
    installation_date   DATE         NOT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    billing_model       VARCHAR(20)  NOT NULL DEFAULT 'POSTPAID',
    prepaid_balance     DECIMAL(15,2) NOT NULL DEFAULT 0,
    customer_id         VARCHAR(10)  NOT NULL REFERENCES customers(id),
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255)
);

CREATE TABLE meter_readings (
    id                  VARCHAR(10) PRIMARY KEY,
    meter_id            VARCHAR(10)  NOT NULL REFERENCES meters(id),
    previous_reading    DECIMAL(15,2) NOT NULL,
    current_reading     DECIMAL(15,2) NOT NULL,
    consumption         DECIMAL(15,2) NOT NULL,
    reading_date        DATE         NOT NULL,
    reading_month       INTEGER      NOT NULL,
    reading_year        INTEGER      NOT NULL,
    captured_by_id      VARCHAR(10)  REFERENCES users(id),
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255),
    CONSTRAINT uq_meter_reading_period UNIQUE (meter_id, reading_month, reading_year)
);

CREATE TABLE tariffs (
    id                      VARCHAR(10) PRIMARY KEY,
    name                    VARCHAR(255) NOT NULL,
    meter_type              VARCHAR(20)  NOT NULL,
    tariff_type             VARCHAR(20)  NOT NULL,
    unit_price              DECIMAL(15,2),
    fixed_charge            DECIMAL(15,2) NOT NULL DEFAULT 0,
    vat_percentage          DECIMAL(5,2)  NOT NULL DEFAULT 0,
    late_penalty_percentage DECIMAL(5,2)  NOT NULL DEFAULT 0,
    effective_from          DATE         NOT NULL,
    effective_to            DATE,
    is_active               BOOLEAN      NOT NULL DEFAULT TRUE,
    version                 INTEGER      NOT NULL DEFAULT 1,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by              VARCHAR(255),
    updated_by              VARCHAR(255)
);

CREATE TABLE tariff_tiers (
    id              VARCHAR(10) PRIMARY KEY,
    tariff_id       VARCHAR(10)  NOT NULL REFERENCES tariffs(id) ON DELETE CASCADE,
    min_units       DECIMAL(15,2) NOT NULL,
    max_units       DECIMAL(15,2),
    price_per_unit  DECIMAL(15,2) NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(255),
    updated_by      VARCHAR(255)
);

CREATE TABLE bills (
    id                  VARCHAR(10) PRIMARY KEY,
    bill_number         VARCHAR(50)  NOT NULL UNIQUE,
    customer_id         VARCHAR(10)  NOT NULL REFERENCES customers(id),
    meter_id            VARCHAR(10)  NOT NULL REFERENCES meters(id),
    meter_reading_id    VARCHAR(10)  UNIQUE REFERENCES meter_readings(id),
    billing_month       INTEGER      NOT NULL,
    billing_year        INTEGER      NOT NULL,
    consumption_amount  DECIMAL(15,2) NOT NULL,
    unit_price          DECIMAL(15,2) NOT NULL,
    fixed_charge        DECIMAL(15,2) NOT NULL DEFAULT 0,
    vat_amount          DECIMAL(15,2) NOT NULL DEFAULT 0,
    penalty_amount      DECIMAL(15,2) NOT NULL DEFAULT 0,
    total_amount        DECIMAL(15,2) NOT NULL,
    amount_paid         DECIMAL(15,2) NOT NULL DEFAULT 0,
    outstanding_balance DECIMAL(15,2) NOT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    due_date            DATE         NOT NULL,
    approved_by_id      VARCHAR(10)  REFERENCES users(id),
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255)
);

CREATE TABLE payments (
    id                  VARCHAR(10) PRIMARY KEY,
    payment_reference   VARCHAR(50)  NOT NULL UNIQUE,
    bill_id             VARCHAR(10)  NOT NULL REFERENCES bills(id),
    customer_id         VARCHAR(10)  NOT NULL REFERENCES customers(id),
    amount_paid         DECIMAL(15,2) NOT NULL,
    payment_method      VARCHAR(30)  NOT NULL,
    payment_date        DATE         NOT NULL,
    processed_by_id     VARCHAR(10)  REFERENCES users(id),
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255)
);

CREATE TABLE notifications (
    id              VARCHAR(10) PRIMARY KEY,
    customer_id     VARCHAR(10)  NOT NULL REFERENCES customers(id),
    message         TEXT         NOT NULL,
    type            VARCHAR(30)  NOT NULL,
    is_read         BOOLEAN      NOT NULL DEFAULT FALSE,
    sent_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(255),
    updated_by      VARCHAR(255)
);

CREATE TABLE prepaid_transactions (
    id                  VARCHAR(10) PRIMARY KEY,
    meter_id            VARCHAR(10)  NOT NULL REFERENCES meters(id),
    customer_id         VARCHAR(10)  NOT NULL REFERENCES customers(id),
    transaction_type    VARCHAR(20)  NOT NULL,
    amount              DECIMAL(15,2) NOT NULL,
    balance_after       DECIMAL(15,2) NOT NULL,
    reference           VARCHAR(50)  NOT NULL UNIQUE,
    processed_by_id     VARCHAR(10)  REFERENCES users(id),
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255)
);

-- Trigger: bill generated notification
CREATE OR REPLACE FUNCTION fn_bill_generated_notification()
RETURNS TRIGGER AS $$
DECLARE
    v_customer_name VARCHAR(255);
    v_message TEXT;
BEGIN
    SELECT full_name INTO v_customer_name FROM customers WHERE id = NEW.customer_id;
    v_message := 'Dear ' || v_customer_name || ', Your ' ||
                 TO_CHAR(TO_DATE(NEW.billing_month::TEXT || '/' || NEW.billing_year::TEXT, 'MM/YYYY'), 'Month YYYY') ||
                 ' utility bill of ' || NEW.total_amount || ' FRW has been successfully processed.';
    INSERT INTO notifications (id, customer_id, message, type, is_read, sent_at, created_at, updated_at)
    VALUES (LPAD(nextval('notification_id_seq')::TEXT, 3, '0'), NEW.customer_id, v_message, 'BILL_GENERATED', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_bill_generated_notification
    AFTER INSERT ON bills FOR EACH ROW EXECUTE FUNCTION fn_bill_generated_notification();

-- Stored procedure: mark bill paid
CREATE OR REPLACE PROCEDURE mark_bill_paid(p_bill_id VARCHAR)
LANGUAGE plpgsql AS $$
DECLARE
    v_customer_id VARCHAR(10);
    v_customer_name VARCHAR(255);
    v_bill_number VARCHAR(50);
    v_total_amount DECIMAL(15,2);
    v_message TEXT;
BEGIN
    SELECT customer_id, bill_number, total_amount INTO v_customer_id, v_bill_number, v_total_amount FROM bills WHERE id = p_bill_id;
    IF NOT FOUND THEN RAISE EXCEPTION 'Bill not found: %', p_bill_id; END IF;
    UPDATE bills SET status = 'PAID', outstanding_balance = 0, amount_paid = total_amount, updated_at = CURRENT_TIMESTAMP WHERE id = p_bill_id;
    SELECT full_name INTO v_customer_name FROM customers WHERE id = v_customer_id;
    v_message := 'Dear ' || v_customer_name || ', Your payment for bill ' || v_bill_number || ' of ' || v_total_amount || ' FRW has been received. Outstanding balance: 0 FRW.';
    INSERT INTO notifications (id, customer_id, message, type, is_read, sent_at, created_at, updated_at)
    VALUES (LPAD(nextval('notification_id_seq')::TEXT, 3, '0'), v_customer_id, v_message, 'PAYMENT_RECEIVED', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
END;
$$;

-- Overdue bills cursor procedure
CREATE OR REPLACE PROCEDURE process_overdue_bills()
LANGUAGE plpgsql AS $$
DECLARE
    overdue_cursor CURSOR FOR
        SELECT b.id, b.customer_id, b.bill_number, b.outstanding_balance, c.full_name AS customer_name
        FROM bills b JOIN customers c ON c.id = b.customer_id
        WHERE b.status IN ('APPROVED', 'PENDING') AND b.due_date < CURRENT_DATE AND b.outstanding_balance > 0;
    rec RECORD;
    v_message TEXT;
BEGIN
    OPEN overdue_cursor;
    LOOP
        FETCH overdue_cursor INTO rec;
        EXIT WHEN NOT FOUND;
        UPDATE bills SET status = 'OVERDUE', updated_at = CURRENT_TIMESTAMP WHERE id = rec.id;
        v_message := 'Dear ' || rec.customer_name || ', Your utility bill ' || rec.bill_number || ' of ' || rec.outstanding_balance || ' FRW is overdue. Please pay immediately.';
        INSERT INTO notifications (id, customer_id, message, type, is_read, sent_at, created_at, updated_at)
        VALUES (LPAD(nextval('notification_id_seq')::TEXT, 3, '0'), rec.customer_id, v_message, 'OVERDUE_REMINDER', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
    END LOOP;
    CLOSE overdue_cursor;
END;
$$;

-- Seed tariffs
INSERT INTO tariffs (id, name, meter_type, tariff_type, unit_price, fixed_charge, vat_percentage, late_penalty_percentage, effective_from, is_active, version)
VALUES
    ('000', 'Water Flat Rate 2024', 'WATER', 'FLAT', 350.00, 2000.00, 18.00, 5.00, '2024-01-01', TRUE, 1),
    ('001', 'Electricity Flat Rate 2024', 'ELECTRICITY', 'FLAT', 120.00, 1500.00, 18.00, 5.00, '2024-01-01', TRUE, 1);

SELECT setval('tariff_id_seq', 1);
