-- Store consumption charge (base amount in FRW) separately from consumption units
ALTER TABLE bills ADD COLUMN IF NOT EXISTS consumption_charge DECIMAL(15,2) NOT NULL DEFAULT 0;

UPDATE bills
SET consumption_charge = consumption_amount * unit_price
WHERE consumption_charge = 0;
