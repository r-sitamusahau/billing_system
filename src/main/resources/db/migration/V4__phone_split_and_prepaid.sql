-- Phone split (country code + local number) and prepaid billing support

ALTER TABLE users ADD COLUMN IF NOT EXISTS country_code VARCHAR(10) NOT NULL DEFAULT '+250';
ALTER TABLE customers ADD COLUMN IF NOT EXISTS country_code VARCHAR(10) NOT NULL DEFAULT '+250';

UPDATE users SET country_code = '+250', phone_number = SUBSTRING(phone_number FROM 5)
WHERE phone_number LIKE '+250%' AND LENGTH(phone_number) > 4;

UPDATE customers SET country_code = '+250', phone_number = SUBSTRING(phone_number FROM 5)
WHERE phone_number LIKE '+250%' AND LENGTH(phone_number) > 4;

ALTER TABLE meters ADD COLUMN IF NOT EXISTS billing_model VARCHAR(20) NOT NULL DEFAULT 'POSTPAID';
ALTER TABLE meters ADD COLUMN IF NOT EXISTS prepaid_balance DECIMAL(15,2) NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS prepaid_transactions (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    meter_id        UUID         NOT NULL REFERENCES meters(id),
    customer_id     UUID         NOT NULL REFERENCES customers(id),
    transaction_type VARCHAR(20) NOT NULL,
    amount          DECIMAL(15,2) NOT NULL,
    balance_after   DECIMAL(15,2) NOT NULL,
    reference       VARCHAR(50)  NOT NULL UNIQUE,
    processed_by_id UUID         REFERENCES users(id),
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(255),
    updated_by      VARCHAR(255)
);

CREATE INDEX idx_prepaid_transactions_meter_id ON prepaid_transactions(meter_id);
