-- Utility Billing System - Initial Schema

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Users
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    full_name       VARCHAR(255) NOT NULL,
    email           VARCHAR(255) NOT NULL UNIQUE,
    phone_number    VARCHAR(50)  NOT NULL,
    password        VARCHAR(255) NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    role            VARCHAR(30)  NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(255),
    updated_by      VARCHAR(255)
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_status ON users(status);
CREATE INDEX idx_users_role ON users(role);

-- Customers
CREATE TABLE customers (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    full_name       VARCHAR(255) NOT NULL,
    national_id     VARCHAR(50)  NOT NULL UNIQUE,
    email           VARCHAR(255) NOT NULL,
    phone_number    VARCHAR(50)  NOT NULL,
    address         TEXT         NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    linked_user_id  UUID REFERENCES users(id),
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(255),
    updated_by      VARCHAR(255)
);

CREATE INDEX idx_customers_national_id ON customers(national_id);
CREATE INDEX idx_customers_email ON customers(email);
CREATE INDEX idx_customers_status ON customers(status);

-- Meters
CREATE TABLE meters (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    meter_number        VARCHAR(100) NOT NULL UNIQUE,
    meter_type          VARCHAR(20)  NOT NULL,
    installation_date   DATE         NOT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    customer_id         UUID         NOT NULL REFERENCES customers(id),
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255)
);

CREATE INDEX idx_meters_meter_number ON meters(meter_number);
CREATE INDEX idx_meters_customer_id ON meters(customer_id);
CREATE INDEX idx_meters_status ON meters(status);

-- Meter Readings
CREATE TABLE meter_readings (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    meter_id            UUID         NOT NULL REFERENCES meters(id),
    previous_reading    DECIMAL(15,2) NOT NULL,
    current_reading     DECIMAL(15,2) NOT NULL,
    consumption         DECIMAL(15,2) NOT NULL,
    reading_date        DATE         NOT NULL,
    reading_month       INTEGER      NOT NULL,
    reading_year        INTEGER      NOT NULL,
    captured_by_id      UUID         REFERENCES users(id),
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255),
    CONSTRAINT uq_meter_reading_period UNIQUE (meter_id, reading_month, reading_year)
);

CREATE INDEX idx_meter_readings_meter_id ON meter_readings(meter_id);
CREATE INDEX idx_meter_readings_period ON meter_readings(reading_year, reading_month);

-- Tariffs
CREATE TABLE tariffs (
    id                      UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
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

CREATE INDEX idx_tariffs_meter_type ON tariffs(meter_type);
CREATE INDEX idx_tariffs_effective ON tariffs(effective_from, effective_to);
CREATE INDEX idx_tariffs_active ON tariffs(is_active);

-- Tariff Tiers
CREATE TABLE tariff_tiers (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tariff_id       UUID          NOT NULL REFERENCES tariffs(id) ON DELETE CASCADE,
    min_units       DECIMAL(15,2) NOT NULL,
    max_units       DECIMAL(15,2),
    price_per_unit  DECIMAL(15,2) NOT NULL,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(255),
    updated_by      VARCHAR(255)
);

CREATE INDEX idx_tariff_tiers_tariff_id ON tariff_tiers(tariff_id);

-- Bills
CREATE TABLE bills (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    bill_number         VARCHAR(50)  NOT NULL UNIQUE,
    customer_id         UUID         NOT NULL REFERENCES customers(id),
    meter_id            UUID         NOT NULL REFERENCES meters(id),
    meter_reading_id    UUID         UNIQUE REFERENCES meter_readings(id),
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
    approved_by_id      UUID         REFERENCES users(id),
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255)
);

CREATE INDEX idx_bills_bill_number ON bills(bill_number);
CREATE INDEX idx_bills_customer_id ON bills(customer_id);
CREATE INDEX idx_bills_status ON bills(status);
CREATE INDEX idx_bills_period ON bills(billing_year, billing_month);

-- Payments
CREATE TABLE payments (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    payment_reference   VARCHAR(50)  NOT NULL UNIQUE,
    bill_id             UUID         NOT NULL REFERENCES bills(id),
    customer_id         UUID         NOT NULL REFERENCES customers(id),
    amount_paid         DECIMAL(15,2) NOT NULL,
    payment_method      VARCHAR(30)  NOT NULL,
    payment_date        DATE         NOT NULL,
    processed_by_id     UUID         REFERENCES users(id),
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255)
);

CREATE INDEX idx_payments_bill_id ON payments(bill_id);
CREATE INDEX idx_payments_customer_id ON payments(customer_id);
CREATE INDEX idx_payments_reference ON payments(payment_reference);

-- Notifications
CREATE TABLE notifications (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id     UUID         NOT NULL REFERENCES customers(id),
    message         TEXT         NOT NULL,
    type            VARCHAR(30)  NOT NULL,
    is_read         BOOLEAN      NOT NULL DEFAULT FALSE,
    sent_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(255),
    updated_by      VARCHAR(255)
);

CREATE INDEX idx_notifications_customer_id ON notifications(customer_id);
CREATE INDEX idx_notifications_is_read ON notifications(is_read);
